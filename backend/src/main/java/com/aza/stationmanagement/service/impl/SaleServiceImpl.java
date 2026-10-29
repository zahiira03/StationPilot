package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.sale.SaleCheckoutDTO;
import com.aza.stationmanagement.dto.sale.SaleCreateDTO;
import com.aza.stationmanagement.dto.sale.SalePaymentRequestDTO;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.CashRegisterSessionException;
import com.aza.stationmanagement.exception.InsufficientStockException;
import com.aza.stationmanagement.exception.InvalidSaleStateException;
import com.aza.stationmanagement.exception.PaymentProcessingException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.SaleMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.SaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepository;
    private final ShopItemRepository shopItemRepository;
    private final CashRegisterSessionRepository sessionRepository;
    private final AppUserRepository appUserRepository;
    private final StationRepository stationRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SaleMapper saleMapper;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public SaleResponseDTO create(SaleCreateDTO requestDTO) {
        AppUser cashier = requireCurrentCashier();
        CashRegisterSession session = requireOpenSession(cashier);
        Map<Long, Integer> requestedQuantities = consolidateLines(requestDTO);

        Sale sale = new Sale();
        sale.setReference(newReference());
        sale.setStation(cashier.getStation());
        sale.setCashier(cashier);
        sale.setCashRegisterSession(session);
        sale.setStatus(SaleStatus.PENDING);
        sale.setSaleType(SaleType.SHOP);
        sale.setCreatedAt(LocalDateTime.now());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> requested : requestedQuantities.entrySet()) {
            ShopItem item = shopItemRepository.findByIdAndStationId(requested.getKey(), cashier.getStation().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Shop item not found with id: " + requested.getKey()));
            validateSellable(item, requested.getValue());

            SaleLine line = new SaleLine();
            line.setSale(sale);
            line.setShopItem(item);
            line.setItemCode(item.getCode());
            line.setItemName(item.getName());
            line.setQuantity(requested.getValue());
            line.setUnitPrice(money(item.getSellingPrice()));
            line.setDiscountAmount(BigDecimal.ZERO.setScale(2));
            line.setLineTotal(money(item.getSellingPrice().multiply(BigDecimal.valueOf(requested.getValue()))));
            sale.getLines().add(line);
            subtotal = subtotal.add(line.getLineTotal());
        }

        sale.setSubtotal(money(subtotal));
        sale.setDiscountAmount(BigDecimal.ZERO.setScale(2));
        sale.setTotalAmount(money(subtotal));
        sale.setAmountPaid(BigDecimal.ZERO.setScale(2));
        sale.setChangeAmount(BigDecimal.ZERO.setScale(2));
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    @Override
    @Transactional
    public SaleResponseDTO checkout(Long saleId, SaleCheckoutDTO requestDTO) {
        AppUser cashier = requireCurrentCashier();
        Sale sale = saleRepository.findWithLockById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + saleId));
        currentUserService.requireSameStation(sale.getStation().getId());
        requireSaleOwner(sale, cashier);
        if (sale.getStatus() != SaleStatus.PENDING) {
            throw new InvalidSaleStateException("Only a pending sale can be paid");
        }
        if (sale.getCashRegisterSession().getStatus() != CashRegisterSessionStatus.OPEN) {
            throw new CashRegisterSessionException("The register session for this sale is closed");
        }

        PaymentSummary paymentSummary = validatePayments(requestDTO.getPayments(), sale.getTotalAmount());
        LocalDateTime now = LocalDateTime.now();

        for (SaleLine line : sale.getLines()) {
            ShopItem item = shopItemRepository.findByIdAndStationIdForUpdate(
                            line.getShopItem().getId(), sale.getStation().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Shop item not found with id: " + line.getShopItem().getId()));
            validateSellable(item, line.getQuantity());
            int before = item.getStock();
            int after = before - line.getQuantity();
            item.setStock(after);
            item.setUpdatedAt(now);
            shopItemRepository.save(item);
            stockMovementRepository.save(saleMovement(sale, item, cashier, before, after, now));
        }

        List<SalePayment> payments = new ArrayList<>();
        for (SalePaymentRequestDTO paymentRequest : requestDTO.getPayments()) {
            SalePayment payment = new SalePayment();
            payment.setSale(sale);
            payment.setPaymentMethod(paymentRequest.getPaymentMethod());
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setAmount(money(paymentRequest.getAmount()));
            payment.setExternalReference(trim(paymentRequest.getExternalReference()));
            payment.setPaidAt(now);
            payment.setCashier(cashier);
            payment.setCashRegisterSession(sale.getCashRegisterSession());
            payment.setOperationKey("SHOP-PAYMENT-" + UUID.randomUUID());
            payment.setCashReceived(paymentRequest.getPaymentMethod() == PaymentMethod.CASH ? money(paymentRequest.getAmount()) : null);
            payment.setChangeGiven(paymentRequest.getPaymentMethod() == PaymentMethod.CASH
                    ? paymentSummary.change()
                    : BigDecimal.ZERO.setScale(2));
            payments.add(payment);
        }
        sale.getPayments().addAll(payments);
        sale.setAmountPaid(paymentSummary.tendered());
        sale.setChangeAmount(paymentSummary.change());
        sale.setPaidAt(now);
        sale.setStatus(SaleStatus.PAID);
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    @Override
    @Transactional
    public SaleResponseDTO cancel(Long saleId) {
        Sale sale = findAccessibleSale(saleId);
        AppUser currentUser = currentUser();
        if (!currentUserService.isAdmin()) {
            requireSaleOwner(sale, currentUser);
        }
        if (sale.getStatus() != SaleStatus.PENDING) {
            throw new InvalidSaleStateException("Only a pending sale can be cancelled; paid sales require a refund");
        }
        sale.setStatus(SaleStatus.CANCELLED);
        sale.setCancelledAt(LocalDateTime.now());
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    @Override
    public SaleResponseDTO findById(Long saleId) {
        Sale sale = findAccessibleSale(saleId);
        if (!currentUserService.isAdmin() && sale.getSaleType() == SaleType.SHOP) {
            requireSaleOwner(sale, currentUser());
        }
        return saleMapper.toResponseDTO(sale);
    }

    @Override
    public Page<SaleResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        }
        currentUserService.requireSameStation(stationId);
        return saleRepository.findAllByStationIdOrderByCreatedAtDesc(stationId, pageable)
                .map(saleMapper::toResponseDTO);
    }

    @Override
    public Page<SaleResponseDTO> findPaidBySession(Long sessionId, Pageable pageable) {
        return findPaidBySession(sessionId, pageable, null);
    }

    @Override
    public Page<SaleResponseDTO> findPaidBySession(Long sessionId, Pageable pageable, SaleType saleType) {
        AppUser cashier = requireCurrentCashier();
        CashRegisterSession session = sessionRepository.findByIdAndStationId(sessionId, cashier.getStation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Register session not found with id: " + sessionId));
        if (!session.getCashier().getId().equals(cashier.getId())) {
            throw new AccessDeniedException("A cashier can only view their own register sales");
        }
        if (saleType != null) {
            return saleRepository.findAllByCashRegisterSessionIdAndStatusAndSaleTypeOrderByPaidAtDescIdDesc(
                    sessionId, SaleStatus.PAID, saleType, pageable).map(saleMapper::toResponseDTO);
        }
        return saleRepository.findAllByCashRegisterSessionIdAndStatusOrderByPaidAtDescIdDesc(
                sessionId, SaleStatus.PAID, pageable).map(saleMapper::toResponseDTO);
    }

    private Map<Long, Integer> consolidateLines(SaleCreateDTO requestDTO) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        requestDTO.getLines().forEach(line -> {
            try {
                quantities.merge(line.getShopItemId(), line.getQuantity(), Math::addExact);
            } catch (ArithmeticException ex) {
                throw new PaymentProcessingException("Requested quantity is outside the supported range");
            }
        });
        return quantities;
    }

    private PaymentSummary validatePayments(List<SalePaymentRequestDTO> payments, BigDecimal total) {
        EnumSet<PaymentMethod> methods = EnumSet.noneOf(PaymentMethod.class);
        BigDecimal tendered = BigDecimal.ZERO;
        BigDecimal electronic = BigDecimal.ZERO;
        boolean hasCash = false;

        for (SalePaymentRequestDTO payment : payments) {
            if (!methods.add(payment.getPaymentMethod())) {
                throw new PaymentProcessingException("A payment method can only appear once per sale");
            }
            BigDecimal amount = money(payment.getAmount());
            tendered = tendered.add(amount);
            if (payment.getPaymentMethod() == PaymentMethod.CASH) {
                hasCash = true;
            } else {
                electronic = electronic.add(amount);
                if (payment.getExternalReference() == null || payment.getExternalReference().isBlank()) {
                    throw new PaymentProcessingException(
                            "An external reference is required for card and mobile payments");
                }
            }
        }

        total = money(total);
        tendered = money(tendered);
        electronic = money(electronic);
        if (electronic.compareTo(total) > 0) {
            throw new PaymentProcessingException("Electronic payments cannot exceed the sale total");
        }
        if (tendered.compareTo(total) < 0) {
            throw new PaymentProcessingException("Payment amount is insufficient");
        }
        if (!hasCash && tendered.compareTo(total) != 0) {
            throw new PaymentProcessingException("Non-cash payments must match the sale total exactly");
        }
        return new PaymentSummary(tendered, money(tendered.subtract(total)));
    }

    private void validateSellable(ShopItem item, int quantity) {
        if (!item.isActive()) {
            throw new InvalidSaleStateException("Item " + item.getCode() + " is inactive");
        }
        if (item.getStock() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for item " + item.getCode() + ": available=" + item.getStock()
                            + ", requested=" + quantity);
        }
    }

    private Sale findAccessibleSale(Long saleId) {
        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + saleId));
        currentUserService.requireSameStation(sale.getStation().getId());
        return sale;
    }

    private AppUser requireCurrentCashier() {
        AppUser user = currentUser();
        if (user.getRole() != RoleType.CASHIER) {
            throw new AccessDeniedException("Only a cashier can create and collect a sale");
        }
        currentUserService.requireSameStation(user.getStation().getId());
        return user;
    }

    private AppUser currentUser() {
        return appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found"));
    }

    private CashRegisterSession requireOpenSession(AppUser cashier) {
        return sessionRepository.findFirstByCashierIdAndStatusOrderByOpenedAtDesc(
                        cashier.getId(), CashRegisterSessionStatus.OPEN)
                .orElseThrow(() -> new CashRegisterSessionException(
                        "An open register session is required before creating a sale"));
    }

    private void requireSaleOwner(Sale sale, AppUser cashier) {
        if (!sale.getCashier().getId().equals(cashier.getId())) {
            throw new AccessDeniedException("A cashier can only modify their own sales");
        }
    }

    private StockMovement saleMovement(Sale sale, ShopItem item, AppUser cashier,
                                       int before, int after, LocalDateTime now) {
        StockMovement movement = new StockMovement();
        movement.setShopItem(item);
        movement.setStation(sale.getStation());
        movement.setPerformedBy(cashier);
        movement.setMovementType(StockMovementType.SALE);
        movement.setQuantity(-sale.getLines().stream()
                .filter(line -> line.getShopItem().getId().equals(item.getId()))
                .findFirst().orElseThrow().getQuantity());
        movement.setStockBefore(before);
        movement.setStockAfter(after);
        movement.setReference(sale.getReference());
        movement.setReason("Stock issued for paid sale");
        movement.setCreatedAt(now);
        return movement;
    }

    private String newReference() {
        return "SALE-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private record PaymentSummary(BigDecimal tendered, BigDecimal change) {
    }
}
