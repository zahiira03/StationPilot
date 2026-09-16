package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.fueltransaction.DispenseCompleteDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelPaymentDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelTransactionCreateDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelTransactionResponseDTO;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.CashRegisterSession;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.Sale;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.StockMovement;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.Transaction;
import com.aza.stationmanagement.entities.enums.CashRegisterSessionStatus;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.PumpStatus;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.SaleStatus;
import com.aza.stationmanagement.entities.enums.StockMovementType;
import com.aza.stationmanagement.entities.enums.TankOperationalStatus;
import com.aza.stationmanagement.entities.enums.TankStockLevel;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.TransactionType;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.InsufficientStockException;
import com.aza.stationmanagement.mapper.FuelTransactionMapper;
import com.aza.stationmanagement.mapper.SaleMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.CashRegisterSessionRepository;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.ReceptionDetailRepository;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.SaleRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.StockMovementRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.AlertLifecycleService;
import com.aza.stationmanagement.service.impl.FuelTransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FuelTransactionServiceImplTest {

    @Mock TransactionRepository transactionRepository;
    @Mock NozzleRepository nozzleRepository;
    @Mock TankRepository tankRepository;
    @Mock ReceptionDetailRepository receptionRepository;
    @Mock StockMovementRepository movementRepository;
    @Mock SaleRepository saleRepository;
    @Mock SalePaymentRepository paymentRepository;
    @Mock CashRegisterSessionRepository sessionRepository;
    @Mock AppUserRepository userRepository;
    @Mock StationRepository stationRepository;
    @Mock FuelTransactionMapper mapper;
    @Mock SaleMapper saleMapper;
    @Mock CurrentUserService currentUser;
    @Mock AlertLifecycleService alertLifecycle;
    @InjectMocks FuelTransactionServiceImpl service;

    private Station station;
    private Tank tank;
    private Nozzle nozzle;
    private AppUser operator;

    @BeforeEach
    void setUp() {
        station = new Station();
        station.setId(1L);
        Grade grade = new Grade();
        grade.setId(2L);
        grade.setStation(station);
        grade.setPricePerLiter(12.50);
        tank = new Tank();
        tank.setId(3L);
        tank.setStation(station);
        tank.setGrade(grade);
        tank.setCurrentStock(1_000);
        tank.setMinimumOperationalStock(100);
        tank.setMinimumAlertLevel(300);
        tank.setCriticalLevel(200);
        tank.setStockLevel(TankStockLevel.NORMAL);
        tank.setOperationalStatus(TankOperationalStatus.ACTIVE);
        Pump pump = new Pump();
        pump.setId(4L);
        pump.setStation(station);
        pump.setPumpStatus(PumpStatus.ACTIVE);
        nozzle = new Nozzle();
        nozzle.setId(5L);
        nozzle.setPump(pump);
        nozzle.setTank(tank);
        nozzle.setNozzleStatus(NozzleStatus.IDLE);
        operator = new AppUser();
        operator.setId(6L);
        operator.setStation(station);
        operator.setRole(RoleType.OPERATOR);
        lenient().when(mapper.toResponseDTO(any())).thenReturn(new FuelTransactionResponseDTO());
    }

    @Test
    void createsAmountRequestWithPriceSnapshot() {
        FuelTransactionCreateDTO request = amountRequest(250, false);
        mockAvailableNozzle();
        when(transactionRepository.sumAuthorizedVolumeByTankAndStatuses(anyLong(), anySet())).thenReturn(0.0);
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(operator));
        when(transactionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(request);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals(20, captor.getValue().getAuthorizedVolume(), 0.000001);
        assertEquals(12.50, captor.getValue().getUnitPrice(), 0.000001);
        assertEquals(TransactionStatus.CREATED, captor.getValue().getTransactionStatus());
    }

    @Test
    void rejectsInsufficientStockAndReportsNoMovement() {
        FuelTransactionCreateDTO request = amountRequest(12_500, false);
        mockAvailableNozzle();
        when(transactionRepository.sumAuthorizedVolumeByTankAndStatuses(anyLong(), anySet())).thenReturn(100.0);

        assertThrows(InsufficientStockException.class, () -> service.create(request));
        verify(transactionRepository, never()).save(any());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void acceptsOnlyRemainingSellableVolumeAfterReservations() {
        FuelTransactionCreateDTO request = amountRequest(12_500, true);
        mockAvailableNozzle();
        when(transactionRepository.sumAuthorizedVolumeByTankAndStatuses(anyLong(), anySet())).thenReturn(100.0);
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(operator));
        when(transactionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(request);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals(800, captor.getValue().getAuthorizedVolume(), 0.000001);
        assertTrue(captor.getValue().isReducedToAvailable());
    }

    @Test
    void blocksNormalSaleForCriticalTank() {
        tank.setStockLevel(TankStockLevel.CRITICAL);
        when(nozzleRepository.findWithLockById(5L)).thenReturn(Optional.of(nozzle));

        assertThrows(BusinessRuleException.class, () -> service.create(amountRequest(100, false)));
        verify(tankRepository, never()).findWithLockById(anyLong());
    }

    @Test
    void completingDispenseCreatesOneMovementAndPaymentPendingSale() {
        Transaction transaction = dispensingTransaction();
        when(transactionRepository.findWithLockById(10L)).thenReturn(Optional.of(transaction));
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(transactionRepository.sumAuthorizedVolumeByTankAndStatusesExcluding(anyLong(), anyLong(), anySet())).thenReturn(0.0);
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(operator));
        when(movementRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(transactionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DispenseCompleteDTO request = new DispenseCompleteDTO();
        request.setActualVolume(12.0);

        service.complete(10L, request);

        assertEquals(988, tank.getCurrentStock(), 0.000001);
        assertEquals(TransactionStatus.DISPENSED, transaction.getTransactionStatus());
        assertEquals(NozzleStatus.IDLE, nozzle.getNozzleStatus());
        assertEquals(SaleStatus.PAYMENT_PENDING, transaction.getSale().getStatus());
        assertEquals(new BigDecimal("150.00"), transaction.getSale().getTotalAmount());
        verify(movementRepository).save(any(StockMovement.class));
        verify(alertLifecycle).synchronizeStockLevel(tank);
    }

    @Test
    void successfulPartialPaymentRemainsAuditableBySession() {
        Transaction transaction = dispensedTransactionWithSale();
        AppUser cashier = new AppUser(); cashier.setId(8L); cashier.setRole(RoleType.CASHIER); cashier.setStation(station);
        CashRegisterSession session = new CashRegisterSession(); session.setId(9L); session.setStatus(CashRegisterSessionStatus.OPEN);
        when(transactionRepository.findWithLockById(10L)).thenReturn(Optional.of(transaction));
        when(saleRepository.findWithLockById(20L)).thenReturn(Optional.of(transaction.getSale()));
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(cashier));
        when(sessionRepository.findFirstByCashierIdAndStatusOrderByOpenedAtDesc(8L, CashRegisterSessionStatus.OPEN)).thenReturn(Optional.of(session));
        when(paymentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponseDTO(any())).thenReturn(new SaleResponseDTO());
        FuelPaymentDTO request = new FuelPaymentDTO();
        request.setPaymentMethod(PaymentMethod.CARD);
        request.setStatus(PaymentStatus.COMPLETED);
        request.setAmount(new BigDecimal("50.00"));
        request.setExternalReference("TPE-123");
        request.setOperationKey("payment-key-001");

        service.pay(10L, request);

        assertEquals(new BigDecimal("50.00"), transaction.getSale().getAmountPaid());
        assertEquals(SaleStatus.PARTIALLY_PAID, transaction.getSale().getStatus());
        verify(paymentRepository).save(argThat(payment -> payment.getCashRegisterSession() == session
                && payment.getCashier() == cashier
                && payment.getStatus() == PaymentStatus.COMPLETED));
    }

    private void mockAvailableNozzle() {
        when(nozzleRepository.findWithLockById(5L)).thenReturn(Optional.of(nozzle));
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
    }

    private FuelTransactionCreateDTO amountRequest(double amount, boolean acceptMaximum) {
        FuelTransactionCreateDTO request = new FuelTransactionCreateDTO();
        request.setNozzleId(5L);
        request.setTransactionType(TransactionType.AMOUNT);
        request.setRequestedAmount(amount);
        request.setAcceptMaximumAvailable(acceptMaximum);
        request.setOperationKey("fuel-request-001");
        return request;
    }

    private Transaction dispensingTransaction() {
        Transaction transaction = new Transaction();
        transaction.setId(10L);
        transaction.setNozzle(nozzle);
        transaction.setOperator(operator);
        transaction.setUnitPrice(12.50);
        transaction.setAuthorizedVolume(20);
        transaction.setTransactionStatus(TransactionStatus.DISPENSING);
        return transaction;
    }

    private Transaction dispensedTransactionWithSale() {
        Transaction transaction = dispensingTransaction();
        transaction.setTransactionStatus(TransactionStatus.DISPENSED);
        Sale sale = new Sale();
        sale.setId(20L);
        sale.setStation(station);
        sale.setStatus(SaleStatus.PAYMENT_PENDING);
        sale.setTotalAmount(new BigDecimal("150.00"));
        sale.setAmountPaid(new BigDecimal("0.00"));
        sale.setChangeAmount(new BigDecimal("0.00"));
        transaction.setSale(sale);
        return transaction;
    }
}
