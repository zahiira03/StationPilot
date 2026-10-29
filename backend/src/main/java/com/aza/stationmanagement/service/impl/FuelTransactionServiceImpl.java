package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.fueltransaction.*;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.*;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.FuelTransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FuelTransactionServiceImpl implements FuelTransactionService {
    private final TransactionRepository transactionRepository;
    private final NozzleRepository nozzleRepository;
    private final TankRepository tankRepository;
    private final ReceptionDetailRepository receptionRepository;
    private final StockMovementRepository movementRepository;
    private final SaleRepository saleRepository;
    private final SalePaymentRepository paymentRepository;
    private final CashRegisterSessionRepository sessionRepository;
    private final AppUserRepository userRepository;
    private final StationRepository stationRepository;
    private final FuelTransactionMapper mapper;
    private final SaleMapper saleMapper;
    private final CurrentUserService currentUser;
    private final AlertLifecycleService alertLifecycle;
    private static final EnumSet<TransactionStatus> ACTIVE = EnumSet.of(TransactionStatus.CREATED, TransactionStatus.DISPENSING);

    @Transactional
    public FuelTransactionResponseDTO create(FuelTransactionCreateDTO dto) {
        currentUser.requireAnyRole("ADMIN", "OPERATOR");
        Optional<Transaction> existing = transactionRepository.findByOperationKey(dto.getOperationKey().trim());
        if (existing.isPresent()) return mapper.toResponseDTO(existing.get());
        Nozzle nozzle = nozzleRepository.findWithLockById(dto.getNozzleId()).orElseThrow(() -> new ResourceNotFoundException("Nozzle not found"));
        access(nozzle);
        validateAvailable(nozzle);
        Tank tank = tankRepository.findWithLockById(nozzle.getTank().getId()).orElseThrow(() -> new ResourceNotFoundException("Tank not found"));
        if (transactionRepository.existsByNozzleIdAndTransactionStatusIn(nozzle.getId(), ACTIVE))
            throw new BusinessRuleException("Nozzle already has an active transaction");
        double price = nozzle.getTank().getGrade().getPricePerLiter();
        if (price <= 0) throw new BusinessRuleException("Fuel price must be positive");
        validateRequest(dto);
        double requested = dto.getTransactionType() == TransactionType.VOLUME ? dto.getRequestedVolume() : dto.getRequestedAmount() / price;
        double reserved = Optional.ofNullable(transactionRepository.sumAuthorizedVolumeByTankAndStatuses(tank.getId(), ACTIVE)).orElse(0.0);
        double sellable = Math.max(0, tank.getCurrentStock() - tank.getMinimumOperationalStock() - reserved);
        boolean reduced = requested > sellable;
        if (reduced && !dto.isAcceptMaximumAvailable())
            throw new InsufficientStockException("Requested volume=" + round3(requested) + " L; maximum available=" + round3(sellable) + " L; maximum amount=" + money(sellable * price) + " DH");
        double authorized = reduced ? sellable : requested;
        if (authorized <= 0) throw new InsufficientStockException("No sellable fuel is available");
        Transaction tx = new Transaction();
        tx.setNozzle(nozzle);
        tx.setOperator(user());
        tx.setTransactionType(dto.getTransactionType());
        tx.setRequestedVolume(dto.getRequestedVolume());
        tx.setRequestedAmount(dto.getRequestedAmount());
        tx.setAuthorizedVolume(authorized);
        tx.setUnitPrice(price);
        tx.setReducedToAvailable(reduced);
        tx.setOperationKey(dto.getOperationKey().trim());
        tx.setTransactionStatus(TransactionStatus.CREATED);
        tx.setCreatedAt(LocalDateTime.now());
        return mapper.toResponseDTO(transactionRepository.save(tx));
    }

    @Transactional
    public FuelTransactionResponseDTO start(Long id) {
        currentUser.requireAnyRole("ADMIN", "OPERATOR");
        Transaction tx = locked(id);
        access(tx.getNozzle());
        require(tx, TransactionStatus.CREATED);
        Nozzle nozzle = nozzleRepository.findWithLockById(tx.getNozzle().getId()).orElseThrow();
        validateAvailable(nozzle);
        nozzle.setNozzleStatus(NozzleStatus.FUELLING);
        nozzleRepository.save(nozzle);
        tx.setTransactionStatus(TransactionStatus.DISPENSING);
        tx.setStartedAt(LocalDateTime.now());
        return mapper.toResponseDTO(transactionRepository.save(tx));
    }

    @Transactional
    public FuelTransactionResponseDTO complete(Long id, DispenseCompleteDTO dto) {
        currentUser.requireAnyRole("ADMIN", "OPERATOR");
        Transaction tx = locked(id);
        access(tx.getNozzle());
        require(tx, TransactionStatus.DISPENSING);
        if (dto.getActualVolume() > tx.getAuthorizedVolume() + 0.000001)
            throw new BusinessRuleException("Actual volume cannot exceed authorized volume");
        Tank tank = tankRepository.findWithLockById(tx.getNozzle().getTank().getId()).orElseThrow();
        requireNoReception(tank.getId());
        double reservedByOthers = Optional.ofNullable(transactionRepository.sumAuthorizedVolumeByTankAndStatusesExcluding(tank.getId(), tx.getId(), ACTIVE)).orElse(0.0);
        double sellable = Math.max(0, tank.getCurrentStock() - tank.getMinimumOperationalStock() - reservedByOthers);
        if (dto.getActualVolume() > sellable + 0.000001)
            throw new InsufficientStockException("Sellable stock changed; maximum available=" + round3(sellable) + " L");
        double before = tank.getCurrentStock(), after = before - dto.getActualVolume();
        tank.setCurrentStock(after);
        recalculate(tank);
        tankRepository.save(tank);
        alertLifecycle.synchronizeStockLevel(tank);
        AppUser operator = user();
        StockMovement m = new StockMovement();
        m.setTank(tank);
        m.setStation(tank.getStation());
        m.setPerformedBy(operator);
        m.setMovementType(StockMovementType.FUEL_SALE);
        m.setQuantity(-dto.getActualVolume());
        m.setStockBefore(before);
        m.setStockAfter(after);
        m.setOperationKey("FUEL-TX-" + tx.getId());
        m.setReference("FUEL-TX-" + tx.getId());
        m.setReason(dto.getIncidentReason() == null ? "Fuel dispensed" : dto.getIncidentReason().trim());
        m.setCreatedAt(LocalDateTime.now());
        movementRepository.save(m);
        BigDecimal total = money(dto.getActualVolume() * tx.getUnitPrice());
        Sale sale = new Sale();
        sale.setReference("FUEL-SALE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        sale.setStation(tank.getStation());
        sale.setSaleType(SaleType.FUEL);
        sale.setStatus(SaleStatus.PAYMENT_PENDING);
        sale.setSubtotal(total);
        sale.setTotalAmount(total);
        sale.setDiscountAmount(BigDecimal.ZERO.setScale(2));
        sale.setAmountPaid(BigDecimal.ZERO.setScale(2));
        sale.setChangeAmount(BigDecimal.ZERO.setScale(2));
        sale.setCreatedAt(LocalDateTime.now());
        sale = saleRepository.save(sale);
        tx.setActualVolume(dto.getActualVolume());
        tx.setAmount(total.doubleValue());
        tx.setDispensedAt(LocalDateTime.now());
        tx.setTransactionStatus(TransactionStatus.DISPENSED);
        tx.setSale(sale);
        sale.setFuelTransaction(tx);
        Nozzle nozzle = tx.getNozzle();
        nozzle.setNozzleStatus(NozzleStatus.IDLE);
        nozzle.setTotalDispensedVolume(nozzle.getTotalDispensedVolume() + dto.getActualVolume());
        nozzleRepository.save(nozzle);
        return mapper.toResponseDTO(transactionRepository.save(tx));
    }

    @Transactional
    public FuelTransactionResponseDTO cancel(Long id, String reason) {
        currentUser.requireAnyRole("ADMIN", "OPERATOR");
        Transaction tx = locked(id);
        access(tx.getNozzle());
        require(tx, TransactionStatus.CREATED);
        tx.setTransactionStatus(TransactionStatus.CANCELLED);
        tx.setCancelledAt(LocalDateTime.now());
        tx.setCancellationReason(reason.trim());
        return mapper.toResponseDTO(transactionRepository.save(tx));
    }

    public FuelTransactionResponseDTO findById(Long id) {
        Transaction tx = transactionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fuel transaction not found"));
        access(tx.getNozzle());
        return mapper.toResponseDTO(tx);
    }

    public Page<FuelTransactionResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId)) throw new ResourceNotFoundException("Station not found");
        currentUser.requireSameStation(stationId);
        return transactionRepository.findAllByNozzlePumpStationIdOrderByCreatedAtDesc(stationId, pageable).map(mapper::toResponseDTO);
    }

    public Page<FuelTransactionResponseDTO> findAwaitingPaymentByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId)) throw new ResourceNotFoundException("Station not found");
        currentUser.requireSameStation(stationId);
        return transactionRepository.findAllByNozzlePumpStationIdAndTransactionStatusAndSaleStatusInOrderByDispensedAtAscIdAsc(
                stationId, TransactionStatus.DISPENSED, EnumSet.of(SaleStatus.PAYMENT_PENDING, SaleStatus.PARTIALLY_PAID), pageable).map(mapper::toResponseDTO);
    }

    @Transactional
    public SaleResponseDTO pay(Long txId, FuelPaymentDTO dto) {
        currentUser.requireAnyRole("CASHIER");
        Transaction tx = locked(txId);
        access(tx.getNozzle());
        require(tx, TransactionStatus.DISPENSED);
        Sale sale = saleRepository.findWithLockById(tx.getSale().getId()).orElseThrow();
        Optional<SalePayment> old = paymentRepository.findByOperationKey(dto.getOperationKey().trim());
        if (old.isPresent()) {
            if (!old.get().getSale().getId().equals(sale.getId()))
                throw new BusinessRuleException("Payment key already used");
            return saleMapper.toResponseDTO(sale);
        }
        AppUser cashier = user();
        if (cashier.getRole() != RoleType.CASHIER)
            throw new AccessDeniedException("Only a cashier can collect payment");
        CashRegisterSession session = sessionRepository.findFirstByCashierIdAndStatusOrderByOpenedAtDesc(cashier.getId(), CashRegisterSessionStatus.OPEN).orElseThrow(() -> new CashRegisterSessionException("An open register session is required"));
        if (sale.getStatus() == SaleStatus.PAID || sale.getStatus() == SaleStatus.UNPAID)
            throw new InvalidSaleStateException("Sale is already finalized");
        BigDecimal remaining = sale.getTotalAmount().subtract(sale.getAmountPaid());
        BigDecimal applied = money(dto.getAmount());
        if (applied.compareTo(remaining) > 0)
            throw new PaymentProcessingException("Payment applied cannot exceed remaining amount");
        SalePayment p = new SalePayment();
        p.setSale(sale);
        p.setPaymentMethod(dto.getPaymentMethod());
        p.setStatus(dto.getStatus());
        p.setAmount(applied);
        p.setExternalReference(trim(dto.getExternalReference()));
        p.setFailureReason(trim(dto.getFailureReason()));
        p.setOperationKey(dto.getOperationKey().trim());
        p.setCashier(cashier);
        p.setCashRegisterSession(session);
        p.setChangeGiven(BigDecimal.ZERO.setScale(2));
        if (dto.getStatus() == PaymentStatus.COMPLETED) {
            validateSuccessfulPayment(dto, applied);
            BigDecimal received = dto.getPaymentMethod() == PaymentMethod.CASH ? money(dto.getCashReceived()) : null;
            p.setCashReceived(received);
            p.setChangeGiven(received == null ? BigDecimal.ZERO.setScale(2) : money(received.subtract(applied)));
            p.setPaidAt(LocalDateTime.now());
            sale.setAmountPaid(money(sale.getAmountPaid().add(applied)));
            sale.setChangeAmount(money(sale.getChangeAmount().add(p.getChangeGiven())));
            sale.setStatus(sale.getAmountPaid().compareTo(sale.getTotalAmount()) == 0 ? SaleStatus.PAID : SaleStatus.PARTIALLY_PAID);
            if (sale.getStatus() == SaleStatus.PAID) sale.setPaidAt(LocalDateTime.now());
        } else if (dto.getStatus() != PaymentStatus.FAILED)
            throw new PaymentProcessingException("Fuel payment attempt must be COMPLETED or FAILED");
        else if (p.getFailureReason() == null) throw new PaymentProcessingException("Failure reason is required");
        if (sale.getCashier() == null) {
            sale.setCashier(cashier);
            sale.setCashRegisterSession(session);
        }
        paymentRepository.save(p);
        sale.getPayments().add(p);
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    @Transactional
    public SaleResponseDTO reportUnpaid(Long id, String reason) {
        currentUser.requireAnyRole("CASHIER");
        Transaction tx = locked(id);
        access(tx.getNozzle());
        require(tx, TransactionStatus.DISPENSED);
        Sale sale = saleRepository.findWithLockById(tx.getSale().getId()).orElseThrow();
        if (sale.getStatus() == SaleStatus.PAID)
            throw new InvalidSaleStateException("Paid sale cannot be reported unpaid");
        sale.setUnpaidReportedAt(LocalDateTime.now());
        sale.setUnpaidReportedBy(user());
        sale.setUnpaidReason(reason.trim());
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    @Transactional
    public SaleResponseDTO confirmUnpaid(Long id) {
        currentUser.requireAnyRole("ADMIN");
        Transaction tx = locked(id);
        access(tx.getNozzle());
        require(tx, TransactionStatus.DISPENSED);
        Sale sale = saleRepository.findWithLockById(tx.getSale().getId()).orElseThrow();
        if (sale.getUnpaidReportedAt() == null)
            throw new BusinessRuleException("Cashier must report the unpaid sale first");
        if (sale.getStatus() == SaleStatus.PAID) throw new InvalidSaleStateException("Paid sale cannot become unpaid");
        sale.setStatus(SaleStatus.UNPAID);
        return saleMapper.toResponseDTO(saleRepository.save(sale));
    }

    private void validateRequest(FuelTransactionCreateDTO d) {
        boolean volume = d.getTransactionType() == TransactionType.VOLUME && d.getRequestedVolume() != null && d.getRequestedAmount() == null;
        boolean amount = d.getTransactionType() == TransactionType.AMOUNT && d.getRequestedAmount() != null && d.getRequestedVolume() == null;
        if (!volume && !amount)
            throw new BusinessRuleException("Provide exactly the request value matching transaction type");
    }

    private void validateAvailable(Nozzle n) {
        if (n.getNozzleStatus() != NozzleStatus.IDLE) throw new BusinessRuleException("Nozzle is not idle");
        if (n.getPump().getPumpStatus() != PumpStatus.ACTIVE) throw new BusinessRuleException("Pump is not active");
        if (n.getTank().getOperationalStatus() != TankOperationalStatus.ACTIVE)
            throw new BusinessRuleException("Tank is not active");
        if (EnumSet.of(TankStockLevel.CRITICAL, TankStockLevel.UNAVAILABLE, TankStockLevel.EMPTY).contains(n.getTank().getStockLevel()))
            throw new BusinessRuleException("Normal fuel sales are blocked for a critical or unavailable tank");
        requireNoReception(n.getTank().getId());
    }

    private void validateSuccessfulPayment(FuelPaymentDTO d, BigDecimal amount) {
        if (d.getPaymentMethod() == PaymentMethod.CASH) {
            if (d.getCashReceived() == null || money(d.getCashReceived()).compareTo(amount) < 0)
                throw new PaymentProcessingException("Cash received must cover applied amount");
        } else {
            if (d.getExternalReference() == null || d.getExternalReference().isBlank())
                throw new PaymentProcessingException("External reference is required");
            if (d.getCashReceived() != null)
                throw new PaymentProcessingException("Cash received is only valid for cash payment");
        }
    }

    private void requireNoReception(Long tankId) {
        if (receptionRepository.existsByTankIdAndDeliveryReceiptDeliveryStatusIn(tankId, EnumSet.of(DeliveryStatus.IN_RECEPTION, DeliveryStatus.PENDING_VALIDATION)))
            throw new BusinessRuleException("Tank is locked by an active reception");
    }

    private void access(Nozzle n) {
        currentUser.requireSameStation(n.getPump().getStation().getId());
    }

    private Transaction locked(Long id) {
        return transactionRepository.findWithLockById(id).orElseThrow(() -> new ResourceNotFoundException("Fuel transaction not found"));
    }

    private void require(Transaction t, TransactionStatus s) {
        if (t.getTransactionStatus() != s) throw new BusinessRuleException("Expected transaction status: " + s);
    }

    private AppUser user() {
        return userRepository.findById(currentUser.userId()).orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private void recalculate(Tank t) {
        double s = t.getCurrentStock();
        t.setStockLevel(s == 0 ? TankStockLevel.EMPTY : s <= t.getMinimumOperationalStock() ? TankStockLevel.UNAVAILABLE : s <= t.getCriticalLevel() ? TankStockLevel.CRITICAL : s <= t.getMinimumAlertLevel() ? TankStockLevel.LOW : TankStockLevel.NORMAL);
    }

    private BigDecimal money(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
