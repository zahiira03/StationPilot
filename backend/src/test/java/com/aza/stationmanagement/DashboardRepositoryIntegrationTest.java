package com.aza.stationmanagement;

import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.repository.projection.FuelDistributionProjection;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DashboardRepositoryIntegrationTest {

    @Autowired com.aza.stationmanagement.repository.SaleLineRepository saleLineRepository;
    @Autowired EntityManager entityManager;

    @Test
    void topProductsAggregateOnlyPaidShopSalesInStationAndPeriod() {
        Station station = station("TOP-A");
        Station other = station("TOP-B");
        ShopItem water = product(station, "WATER");
        ShopItem oil = product(station, "OIL");
        productSale(station, water, 3, from, SaleStatus.PAID, "top-1");
        productSale(station, water, 4, to.minusSeconds(1), SaleStatus.PAID, "top-2");
        productSale(station, oil, 5, from.plusDays(1), SaleStatus.PAID, "top-3");
        productSale(station, water, 100, to, SaleStatus.PAID, "outside");
        productSale(station, water, 100, from.minusSeconds(1), SaleStatus.PAID, "before");
        productSale(station, water, 100, from, SaleStatus.CANCELLED, "cancelled");
        productSale(other, product(other, "OTHER"), 200, from, SaleStatus.PAID, "other");
        entityManager.flush();
        entityManager.clear();
        var result = saleLineRepository.findTopProducts(station.getId(), from, to,
                org.springframework.data.domain.PageRequest.of(0, 5));
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getProductId()).isEqualTo(water.getId());
        assertThat(result.get(0).getQuantity()).isEqualTo(7L);
        assertThat(result.get(0).getAmountMad()).isEqualByComparingTo("70");
        assertThat(result.get(1).getQuantity()).isEqualTo(5L);
        assertThat(saleLineRepository.findTopProducts(station.getId(), from, to,
                org.springframework.data.domain.PageRequest.of(0, 1))).hasSize(1);
    }

    private ShopItem product(Station station, String code) {
        ShopItem item = new ShopItem();
        item.setCode(code);
        item.setName(code);
        item.setStation(station);
        item.setSellingPrice(BigDecimal.TEN);
        item.setCreatedAt(from);
        item.setUpdatedAt(from);
        entityManager.persist(item);
        return item;
    }

    private void productSale(Station station, ShopItem item, int quantity,
                             LocalDateTime paidAt, SaleStatus status, String reference) {
        Sale sale = sale(station, SaleType.SHOP, reference);
        sale.setStatus(status);
        sale.setPaidAt(paidAt);
        SaleLine line = new SaleLine();
        line.setSale(sale);
        line.setShopItem(item);
        line.setItemCode(item.getCode());
        line.setItemName(item.getName());
        line.setQuantity(quantity);
        line.setUnitPrice(BigDecimal.TEN);
        line.setLineTotal(BigDecimal.TEN.multiply(BigDecimal.valueOf(quantity)));
        entityManager.persist(line);
    }
    @Autowired TransactionRepository transactionRepository;
    @Autowired SalePaymentRepository salePaymentRepository;

    private final LocalDateTime from = LocalDateTime.of(2026, 9, 1, 0, 0);
    private final LocalDateTime to = LocalDateTime.of(2026, 9, 20, 0, 0);

    @Test
    void repositoryQueriesSeparateDistributionActivityFromConfirmedFuelCollections() {
        Station station = station("ST-A");
        Station otherStation = station("ST-B");
        AppUser cashier = cashier(station, "cashier-a");
        CashRegisterSession session = session(station, cashier);
        AppUser otherCashier = cashier(otherStation, "cashier-b");
        CashRegisterSession otherSession = session(otherStation, otherCashier, "SESSION-OTHER");
        Nozzle nozzle = nozzle(station, "A");
        Nozzle otherNozzle = nozzle(otherStation, "B");

        transaction(nozzle, TransactionStatus.DISPENSED, 40.0, from.plusDays(1), "tx-1");
        transaction(nozzle, TransactionStatus.DISPENSED, 50.0, from.plusDays(2), "tx-2");
        transaction(nozzle, TransactionStatus.CANCELLED, 70.0, from.plusDays(3), "tx-cancelled");
        transaction(nozzle, TransactionStatus.DISPENSED, 80.0, to.plusDays(1), "tx-outside-period");
        transaction(otherNozzle, TransactionStatus.DISPENSED, 100.0, from.plusDays(1), "tx-other-station");

        Sale fuelSale = sale(station, SaleType.FUEL, "fuel-sale");
        SalePayment cashPayment = payment(fuelSale, cashier, session, PaymentStatus.COMPLETED,
                "300.00", from.plusDays(4), "pay-completed");
        cashPayment.setCashReceived(new BigDecimal("350.00"));
        cashPayment.setChangeGiven(new BigDecimal("50.00"));
        payment(fuelSale, cashier, session, PaymentStatus.COMPLETED, "200.00", from.plusDays(5), "pay-partial");
        payment(fuelSale, cashier, session, PaymentStatus.PENDING, "900.00", null, "pay-pending");
        payment(fuelSale, cashier, session, PaymentStatus.FAILED, "700.00", null, "pay-failed");
        payment(fuelSale, cashier, session, PaymentStatus.COMPLETED, "600.00", to.plusDays(1), "pay-outside-period");
        Sale shopSale = sale(station, SaleType.SHOP, "shop-sale");
        payment(shopSale, cashier, session, PaymentStatus.COMPLETED, "450.00", from.plusDays(4), "pay-shop");
        Sale otherFuelSale = sale(otherStation, SaleType.FUEL, "other-fuel-sale");
        payment(otherFuelSale, otherCashier, otherSession, PaymentStatus.COMPLETED,
                "999.00", from.plusDays(4), "pay-other-station");

        entityManager.flush();
        entityManager.clear();

        FuelDistributionProjection distribution = transactionRepository.getFuelDistributionKpis(
                station.getId(), TransactionStatus.DISPENSED, from, to);
        BigDecimal collected = salePaymentRepository.sumCollectedAmountByStationAndPeriod(
                station.getId(), SaleType.FUEL, PaymentStatus.COMPLETED, from, to);

        assertThat(distribution.getTotalVolume()).isEqualTo(90.0);
        assertThat(distribution.getTransactionCount()).isEqualTo(2L);
        assertThat(collected).isEqualByComparingTo("500.00");

        FuelDistributionProjection distributionPeriod = transactionRepository.getFuelDistributionKpis(
                station.getId(), TransactionStatus.DISPENSED, from.plusDays(1), from.plusDays(3));
        BigDecimal collectedDuringDistribution = salePaymentRepository.sumCollectedAmountByStationAndPeriod(
                station.getId(), SaleType.FUEL, PaymentStatus.COMPLETED, from.plusDays(1), from.plusDays(3));
        FuelDistributionProjection paymentPeriod = transactionRepository.getFuelDistributionKpis(
                station.getId(), TransactionStatus.DISPENSED, from.plusDays(4), from.plusDays(6));
        BigDecimal collectedDuringPayment = salePaymentRepository.sumCollectedAmountByStationAndPeriod(
                station.getId(), SaleType.FUEL, PaymentStatus.COMPLETED, from.plusDays(4), from.plusDays(6));

        assertThat(distributionPeriod.getTotalVolume()).isEqualTo(90.0);
        assertThat(collectedDuringDistribution).isZero();
        assertThat(paymentPeriod.getTransactionCount()).isZero();
        assertThat(collectedDuringPayment).isEqualByComparingTo("500.00");
    }

    private Station station(String code) {
        Station station = new Station();
        station.setCode(code);
        station.setName(code);
        entityManager.persist(station);
        return station;
    }

    private AppUser cashier(Station station, String username) {
        AppUser user = new AppUser();
        user.setCode(username);
        user.setFirstName("Cashier");
        user.setLastName("Test");
        user.setUsername(username);
        user.setEmail(username + "@test.local");
        user.setPassword("encoded");
        user.setRole(RoleType.CASHIER);
        user.setUserStatus(UserStatus.ACTIVE);
        user.setStation(station);
        entityManager.persist(user);
        return user;
    }

    private CashRegisterSession session(Station station, AppUser cashier) {
        return session(station, cashier, "SESSION-TEST");
    }

    private CashRegisterSession session(Station station, AppUser cashier, String reference) {
        CashRegisterSession session = new CashRegisterSession();
        session.setReference(reference);
        session.setStation(station);
        session.setCashier(cashier);
        session.setStatus(CashRegisterSessionStatus.OPEN);
        session.setOpenedAt(from);
        entityManager.persist(session);
        return session;
    }

    private Nozzle nozzle(Station station, String suffix) {
        Grade grade = new Grade();
        grade.setCode("GRADE-" + suffix);
        grade.setName("Grade " + suffix);
        grade.setPricePerLiter(10);
        grade.setStation(station);
        entityManager.persist(grade);

        Tank tank = new Tank();
        tank.setCode("TANK-" + suffix);
        tank.setName("Tank " + suffix);
        tank.setStation(station);
        tank.setGrade(grade);
        entityManager.persist(tank);

        Pump pump = new Pump();
        pump.setCode("PUMP-" + suffix);
        pump.setIslandCode("ISLAND-" + suffix);
        pump.setStation(station);
        entityManager.persist(pump);

        Nozzle nozzle = new Nozzle();
        nozzle.setCode("NOZZLE-" + suffix);
        nozzle.setNozzleStatus(NozzleStatus.IDLE);
        nozzle.setFlowRate(20);
        nozzle.setPump(pump);
        nozzle.setTank(tank);
        entityManager.persist(nozzle);
        return nozzle;
    }

    private void transaction(Nozzle nozzle, TransactionStatus status, double volume,
                             LocalDateTime dispensedAt, String operationKey) {
        Transaction transaction = new Transaction();
        transaction.setTransactionType(TransactionType.VOLUME);
        transaction.setAuthorizedVolume(volume);
        transaction.setActualVolume(volume);
        transaction.setUnitPrice(10);
        transaction.setAmount(volume * 10);
        transaction.setTransactionStatus(status);
        transaction.setOperationKey(operationKey);
        transaction.setCreatedAt(from);
        transaction.setDispensedAt(dispensedAt);
        transaction.setNozzle(nozzle);
        transaction.setOperator(cashier(nozzle.getPump().getStation(), "operator-" + operationKey));
        entityManager.persist(transaction);
    }

    private Sale sale(Station station, SaleType type, String reference) {
        Sale sale = new Sale();
        sale.setReference(reference);
        sale.setStation(station);
        sale.setSaleType(type);
        sale.setStatus(SaleStatus.PAYMENT_PENDING);
        sale.setCreatedAt(from);
        entityManager.persist(sale);
        return sale;
    }

    private SalePayment payment(Sale sale, AppUser cashier, CashRegisterSession session, PaymentStatus status,
                         String amount, LocalDateTime paidAt, String operationKey) {
        SalePayment payment = new SalePayment();
        payment.setSale(sale);
        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setStatus(status);
        payment.setAmount(new BigDecimal(amount));
        payment.setCashReceived(new BigDecimal(amount));
        payment.setChangeGiven(BigDecimal.ZERO);
        payment.setOperationKey(operationKey);
        payment.setCashier(cashier);
        payment.setCashRegisterSession(session);
        payment.setPaidAt(paidAt);
        entityManager.persist(payment);
        return payment;
    }
}
