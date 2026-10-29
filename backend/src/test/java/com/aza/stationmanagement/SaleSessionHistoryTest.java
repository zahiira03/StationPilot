package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.sale.*;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.InvalidSaleStateException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.SaleMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.SaleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SaleSessionHistoryTest {
    @Mock SaleRepository sales;
    @Mock ShopItemRepository items;
    @Mock CashRegisterSessionRepository sessions;
    @Mock AppUserRepository users;
    @Mock StationRepository stations;
    @Mock StockMovementRepository movements;
    @Mock SaleMapper mapper;
    @Mock CurrentUserService currentUser;
    @InjectMocks SaleServiceImpl service;

    private AppUser cashier;
    private CashRegisterSession session;
    private ShopItem item;

    @BeforeEach
    void setUp() {
        Station station = new Station();
        station.setId(1L);
        cashier = new AppUser();
        cashier.setId(2L);
        cashier.setRole(RoleType.CASHIER);
        cashier.setStation(station);
        session = new CashRegisterSession();
        session.setId(3L);
        session.setStation(station);
        session.setCashier(cashier);
        session.setStatus(CashRegisterSessionStatus.OPEN);
        when(currentUser.userId()).thenReturn(2L);
        when(users.findById(2L)).thenReturn(Optional.of(cashier));
        item = new ShopItem();
        item.setId(4L);
        item.setStation(station);
        item.setCode("TEST");
        item.setName("Produit");
        item.setActive(true);
        item.setStock(10);
        item.setSellingPrice(new BigDecimal("67.00"));
    }

    @Test
    void consecutiveSalesAndPaymentsRemainInTheSameSession() {
        when(sessions.findFirstByCashierIdAndStatusOrderByOpenedAtDesc(2L, CashRegisterSessionStatus.OPEN))
                .thenReturn(Optional.of(session));
        when(items.findByIdAndStationId(4L, 1L)).thenReturn(Optional.of(item));
        when(items.findByIdAndStationIdForUpdate(4L, 1L)).thenReturn(Optional.of(item));
        when(sales.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            if (sale.getId() == null) sale.setId((long) item.getStock());
            return sale;
        });
        when(mapper.toResponseDTO(any())).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            when(sales.findWithLockById(sale.getId())).thenReturn(Optional.of(sale));
            SaleResponseDTO dto = new SaleResponseDTO();
            dto.setId(sale.getId());
            dto.setStatus(sale.getStatus());
            dto.setCashRegisterSessionId(sale.getCashRegisterSession().getId());
            dto.setChangeAmount(sale.getChangeAmount());
            return dto;
        });
        SaleLineRequestDTO line = new SaleLineRequestDTO();
        line.setShopItemId(4L);
        line.setQuantity(1);
        SaleCreateDTO create = new SaleCreateDTO();
        create.setLines(List.of(line));

        for (int i = 0; i < 2; i++) {
            SaleResponseDTO pending = service.create(create);
            SaleResponseDTO paid = service.checkout(pending.getId(), cashPayment());
            Sale saved = sales.findWithLockById(paid.getId()).orElseThrow();
            assertEquals(SaleStatus.PAID, paid.getStatus());
            assertEquals(3L, paid.getCashRegisterSessionId());
            assertEquals(new BigDecimal("33.00"), paid.getChangeAmount());
            assertSame(session, saved.getPayments().getFirst().getCashRegisterSession());
            assertEquals(PaymentStatus.COMPLETED, saved.getPayments().getFirst().getStatus());
            assertNotNull(saved.getPaidAt());
        }
        assertEquals(8, item.getStock());
        verify(movements, times(2)).save(any(StockMovement.class));
    }

    @Test
    void cannotCollectAnAlreadyPaidSaleAgain() {
        Sale sale = new Sale();
        sale.setStation(cashier.getStation());
        sale.setCashier(cashier);
        sale.setStatus(SaleStatus.PAID);
        when(sales.findWithLockById(5L)).thenReturn(Optional.of(sale));
        assertThrows(InvalidSaleStateException.class, () -> service.checkout(5L, cashPayment()));
        verifyNoInteractions(items, movements);
        verify(sales, never()).save(any());
    }

    @Test
    void historyIncludesPaidSalesInAClosedOwnedSession() {
        session.setStatus(CashRegisterSessionStatus.CLOSED);
        when(sessions.findByIdAndStationId(3L, 1L)).thenReturn(Optional.of(session));
        PageRequest page = PageRequest.of(0, 20);
        Sale sale = new Sale();
        SaleResponseDTO dto = new SaleResponseDTO();
        when(sales.findAllByCashRegisterSessionIdAndStatusOrderByPaidAtDescIdDesc(3L, SaleStatus.PAID, page))
                .thenReturn(new PageImpl<>(List.of(sale), page, 1));
        when(mapper.toResponseDTO(sale)).thenReturn(dto);
        assertEquals(List.of(dto), service.findPaidBySession(3L, page).getContent());
        verify(currentUser).requireSameStation(1L);
    }

    @Test
    void cannotReadAnotherCashiersSession() {
        AppUser otherCashier = new AppUser();
        otherCashier.setId(99L);
        session.setCashier(otherCashier);
        when(sessions.findByIdAndStationId(3L, 1L)).thenReturn(Optional.of(session));
        assertThrows(AccessDeniedException.class, () -> service.findPaidBySession(3L, PageRequest.of(0, 20)));
        verifyNoInteractions(sales, mapper);
    }

    @Test
    void cannotReadASessionOutsideTheCashiersStation() {
        when(sessions.findByIdAndStationId(3L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findPaidBySession(3L, PageRequest.of(0, 20)));
        verifyNoInteractions(sales, mapper);
    }

    @Test
    void filtersProductsAndFuelBeforePagination() {
        when(sessions.findByIdAndStationId(3L, 1L)).thenReturn(Optional.of(session));
        PageRequest page = PageRequest.of(1, 20);
        for (SaleType type : SaleType.values()) {
            Sale sale = new Sale();
            sale.setSaleType(type);
            SaleResponseDTO dto = new SaleResponseDTO();
            dto.setSaleType(type);
            when(sales.findAllByCashRegisterSessionIdAndStatusAndSaleTypeOrderByPaidAtDescIdDesc(
                    3L, SaleStatus.PAID, type, page)).thenReturn(new PageImpl<>(List.of(sale), page, 21));
            when(mapper.toResponseDTO(sale)).thenReturn(dto);
            var result = service.findPaidBySession(3L, page, type);
            assertEquals(type, result.getContent().getFirst().getSaleType());
            assertEquals(21, result.getTotalElements());
            assertEquals(1, result.getNumber());
        }
        verify(sales, never()).findAllByCashRegisterSessionIdAndStatusOrderByPaidAtDescIdDesc(any(), any(), any());
    }

    private SaleCheckoutDTO cashPayment() {
        SalePaymentRequestDTO payment = new SalePaymentRequestDTO();
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setAmount(new BigDecimal("100.00"));
        SaleCheckoutDTO request = new SaleCheckoutDTO();
        request.setPayments(List.of(payment));
        return request;
    }
}
