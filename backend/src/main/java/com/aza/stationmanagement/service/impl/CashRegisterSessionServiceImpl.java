package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.cashregistersession.CashRegisterCloseDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterOpenDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterSessionResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.CashRegisterSession;
import com.aza.stationmanagement.entities.enums.CashRegisterSessionStatus;
import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.exception.CashRegisterSessionException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.CashRegisterSessionMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.CashRegisterSessionRepository;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.CashRegisterSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CashRegisterSessionServiceImpl implements CashRegisterSessionService {

    private final CashRegisterSessionRepository sessionRepository;
    private final AppUserRepository appUserRepository;
    private final StationRepository stationRepository;
    private final SalePaymentRepository paymentRepository;
    private final CashRegisterSessionMapper sessionMapper;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public CashRegisterSessionResponseDTO open(CashRegisterOpenDTO requestDTO) {
        AppUser cashier = requireCurrentCashier();
        if (sessionRepository.existsByCashierIdAndStatus(cashier.getId(), CashRegisterSessionStatus.OPEN)) {
            throw new CashRegisterSessionException("The cashier already has an open register session");
        }

        CashRegisterSession session = new CashRegisterSession();
        session.setReference(newReference("REGISTER"));
        session.setStation(cashier.getStation());
        session.setCashier(cashier);
        session.setStatus(CashRegisterSessionStatus.OPEN);
        session.setOpeningBalance(money(requestDTO.getOpeningBalance()));
        session.setOpenedAt(LocalDateTime.now());
        return sessionMapper.toResponseDTO(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public CashRegisterSessionResponseDTO close(Long sessionId, CashRegisterCloseDTO requestDTO) {
        AppUser cashier = requireCurrentCashier();
        CashRegisterSession session = sessionRepository.findByIdAndStationId(sessionId, cashier.getStation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Register session not found with id: " + sessionId));
        if (!session.getCashier().getId().equals(cashier.getId())) {
            throw new CashRegisterSessionException("A cashier can only close their own register session");
        }
        if (session.getStatus() != CashRegisterSessionStatus.OPEN) {
            throw new CashRegisterSessionException("The register session is already closed");
        }

        BigDecimal cashReceived = paymentRepository.sumAmountBySessionMethodAndStatus(
                sessionId, PaymentMethod.CASH, PaymentStatus.COMPLETED);
        BigDecimal changeGiven = paymentRepository.sumChangeGivenBySessionAndStatus(
                sessionId, PaymentStatus.COMPLETED);
        BigDecimal expected = session.getOpeningBalance().add(cashReceived).subtract(changeGiven);
        BigDecimal actual = money(requestDTO.getActualClosingBalance());

        session.setExpectedClosingBalance(money(expected));
        session.setActualClosingBalance(actual);
        session.setDifference(money(actual.subtract(expected)));
        session.setClosedAt(LocalDateTime.now());
        session.setStatus(CashRegisterSessionStatus.CLOSED);
        return sessionMapper.toResponseDTO(sessionRepository.save(session));
    }

    @Override
    public CashRegisterSessionResponseDTO findCurrent() {
        AppUser cashier = requireCurrentCashier();
        CashRegisterSession session = sessionRepository
                .findFirstByCashierIdAndStatusOrderByOpenedAtDesc(cashier.getId(), CashRegisterSessionStatus.OPEN)
                .orElseThrow(() -> new CashRegisterSessionException("No open register session was found"));
        return sessionMapper.toResponseDTO(session);
    }

    @Override
    public Page<CashRegisterSessionResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        }
        currentUserService.requireSameStation(stationId);
        return sessionRepository.findAllByStationIdOrderByOpenedAtDesc(stationId, pageable)
                .map(sessionMapper::toResponseDTO);
    }

    @Override
    public Page<CashRegisterSessionResponseDTO> findMine(Pageable pageable) {
        AppUser cashier = requireCurrentCashier();
        return sessionRepository.findAllByCashierIdAndStationIdOrderByOpenedAtDescIdDesc(
                cashier.getId(), cashier.getStation().getId(), pageable).map(sessionMapper::toResponseDTO);
    }

    private AppUser requireCurrentCashier() {
        AppUser user = appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found"));
        if (user.getRole() != RoleType.CASHIER) {
            throw new CashRegisterSessionException("Only a cashier can operate a register session");
        }
        currentUserService.requireSameStation(user.getStation().getId());
        return user;
    }

    private String newReference(String prefix) {
        return prefix + "-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
