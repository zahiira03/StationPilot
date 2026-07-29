package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.transaction.*;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.Transaction;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.TransactionMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.service.interfaces.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final NozzleRepository nozzleRepository;
    private final PumpRepository pumpRepository;
    private final TankRepository tankRepository;
    private final AppUserRepository appUserRepository;
    private final TransactionMapper transactionMapper;
    private final StationRepository stationRepository;

    @Override
    @Transactional
    public TransactionResponseDTO start(TransactionStartDTO requestDTO) {

        Nozzle nozzle = nozzleRepository.findById(requestDTO.getNozzleId())
                .orElseThrow(() -> new ResourceNotFoundException("Nozzle not found with id: " + requestDTO.getNozzleId()));

        AppUser operator = appUserRepository.findById(requestDTO.getOperatorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                                "Operator not found with id: " + requestDTO.getOperatorId()
                        )
                );

        validateNozzleForStart(nozzle);
        validateOperatorForTransaction(operator,nozzle);


        boolean transactionAlreadyInProgress = transactionRepository.existsByNozzleIdAndTransactionStatus(
                                nozzle.getId(),
                                TransactionStatus.IN_PROGRESS
                        );

        if (transactionAlreadyInProgress) {
            throw new BusinessRuleException(
                    "A transaction is already in progress for nozzle " + nozzle.getCode());
        }

        Grade grade = nozzle.getGrade();

        if (grade == null) {
            throw new BusinessRuleException("Nozzle is not assigned to a grade");
        }

        Tank tank = grade.getTank();

        if (tank == null) {
            throw new BusinessRuleException("Grade is not assigned to a tank");
        }

        /*
         * Vérification défensive de la cohérence des stations.
         */
        if (tank.getStation() == null
                || !tank.getStation().getId().equals(
                nozzle.getPump().getStation().getId()
        )) {

            throw new BusinessRuleException(
                    "Pump and tank must belong to the same station"
            );
        }

        double unitPrice = grade.getPricePerLiter();


        if (unitPrice <= 0.0) {
            throw new BusinessRuleException(
                    "Grade price per liter must be greater than zero"
            );
        }

        double volume;
        double amount;


        switch (requestDTO.getTransactionType()) {

            case VOLUME -> {
                volume = requestDTO.getRequestedValue();
                amount = volume * unitPrice;
            }

            case AMOUNT -> {
                amount = requestDTO.getRequestedValue();
                volume = amount / unitPrice;
            }

            default -> throw new BusinessRuleException(
                    "Unsupported transaction type"
            );
        }

        /*
         * Le stock doit couvrir tout le volume demandé.
         */
        if (tank.getCurrentStock() < volume) {
            throw new BusinessRuleException(
                    "Insufficient fuel stock in the tank. "
                            + "Requested volume: " + volume
                            + ", available stock: "
                            + tank.getCurrentStock()
            );
        }

        Transaction transaction = transactionMapper.toEntity(requestDTO);

        transaction.setNozzle(nozzle);
        transaction.setOperator(operator);
        transaction.setCashier(null);
        transaction.setUnitPrice(unitPrice);
        transaction.setVolume(volume);
        transaction.setAmount(amount);

        transaction.setTransactionStatus(TransactionStatus.IN_PROGRESS);

        transaction.setStartDate(LocalDateTime.now());
        transaction.setEndDate(null);

        transaction.setPaymentMethod(null);
        transaction.setPaid(false);
        transaction.setCancellationReason(null);
        nozzle.setNozzleStatus(NozzleStatus.FUELLING);

        Transaction savedTransaction = transactionRepository.save(transaction);


        nozzleRepository.save(nozzle);

        return transactionMapper.toResponseDTO(savedTransaction);
    }

    @Override
    public TransactionResponseDTO findById(Long transactionId) {

        Transaction transaction = findTransactionOrThrow(transactionId);

        return transactionMapper.toResponseDTO(transaction);
    }

    @Override
    public List<TransactionSummaryResponseDTO> findAllByStation(Long stationId) {

        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException(
                    "Station not found with id: " + stationId
            );
        }

        return transactionRepository
                .findAllByNozzlePumpStationIdOrderByStartDateDesc(
                        stationId
                )
                .stream()
                .map(transactionMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    public List<TransactionSummaryResponseDTO> findAllByPump(Long pumpId) {

        if (!pumpRepository.existsById(pumpId)) {
            throw new ResourceNotFoundException(
                    "Pump not found with id: " + pumpId
            );
        }

        return transactionRepository
                .findAllByNozzlePumpIdOrderByStartDateDesc(pumpId)
                .stream()
                .map(transactionMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    public List<TransactionSummaryResponseDTO> findAllByNozzle(Long nozzleId) {

        if (!nozzleRepository.existsById(nozzleId)) {
            throw new ResourceNotFoundException(
                    "Nozzle not found with id: " + nozzleId
            );
        }

        return transactionRepository
                .findAllByNozzleIdOrderByStartDateDesc(nozzleId)
                .stream()
                .map(transactionMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public TransactionResponseDTO complete(Long transactionId) {

        Transaction transaction = findTransactionOrThrow(transactionId);

        validateTransactionCanBeCompleted(transaction);

        Nozzle nozzle = transaction.getNozzle();
        Pump pump = nozzle.getPump();
        Grade grade = nozzle.getGrade();
        Tank tank = grade.getTank();


        double distributedVolume = transaction.getVolume();

        if (tank.getCurrentStock() < distributedVolume) {
            throw new BusinessRuleException(
                    "Insufficient fuel stock in the tank"
            );
        }

        tank.setCurrentStock(tank.getCurrentStock() - distributedVolume);
        nozzle.setTotalDispensedVolume(nozzle.getTotalDispensedVolume() + distributedVolume);
        pump.setTotalDispensedVolume(pump.getTotalDispensedVolume() + distributedVolume);

        transaction.setEndDate(LocalDateTime.now());
        transaction.setTransactionStatus(TransactionStatus.PENDING_PAYMENT);
        nozzle.setNozzleStatus(NozzleStatus.IDLE);

        Transaction updatedTransaction = transactionRepository.save(transaction);

        nozzleRepository.save(nozzle);
        pumpRepository.save(pump);
        tankRepository.save(tank);

        return transactionMapper.toResponseDTO(updatedTransaction);
    }

    @Override
    @Transactional
    public TransactionResponseDTO pay(Long transactionId, TransactionPaymentDTO requestDTO) {

        Transaction transaction = findTransactionOrThrow(transactionId);

        if (transaction.isPaid()) {
            throw new BusinessRuleException("Transaction is already paid");
        }

        if (transaction.getTransactionStatus() != TransactionStatus.PENDING_PAYMENT) {

            throw new BusinessRuleException("Only a PENDING_PAYMENT transaction can be paid");
        }



        AppUser cashier = appUserRepository.findById(requestDTO.getCashierId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cashier not found with id: " + requestDTO.getCashierId()));

        validateCashierForPayment(cashier,transaction);

        transaction.setCashier(cashier);
        transaction.setPaymentMethod(requestDTO.getPaymentMethod());
        transaction.setPaid(true);
        transaction.setTransactionStatus(TransactionStatus.COMPLETED);
        Transaction paidTransaction = transactionRepository.save(transaction);

        return transactionMapper.toResponseDTO(paidTransaction);
    }

    @Override
    @Transactional
    public TransactionResponseDTO cancel(Long transactionId, TransactionCancelDTO requestDTO) {

        Transaction transaction = findTransactionOrThrow(transactionId);

        if (transaction.getTransactionStatus() != TransactionStatus.IN_PROGRESS) {

            throw new BusinessRuleException(
                    "Only an in-progress transaction can be cancelled"
            );
        }

        if (transaction.isPaid()) {
            throw new BusinessRuleException(
                    "A paid transaction cannot be cancelled"
            );
        }

        Nozzle nozzle = transaction.getNozzle();

        transaction.setTransactionStatus(TransactionStatus.CANCELLED);

        transaction.setCancellationReason(requestDTO.getReason().trim());
        transaction.setEndDate(LocalDateTime.now());

        nozzle.setNozzleStatus(NozzleStatus.IDLE);

        Transaction cancelledTransaction = transactionRepository.save(transaction);

        nozzleRepository.save(nozzle);

        return transactionMapper.toResponseDTO(cancelledTransaction);
    }



    private Transaction findTransactionOrThrow(Long transactionId) {

        return transactionRepository
                .findById(transactionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Transaction not found with id: "
                                        + transactionId
                        )
                );
    }

    private void validateOperatorForTransaction(AppUser operator, Nozzle nozzle) {

        if (operator.getRole() != RoleType.OPERATOR) {
            throw new BusinessRuleException("The selected user must have the OPERATOR role");
        }

        if (operator.getUserStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "The operator must be ACTIVE to start a transaction"
            );
        }

        if (operator.getStation() == null
                || !operator.getStation().getId().equals(
                nozzle.getPump().getStation().getId()
        )) {

            throw new BusinessRuleException(
                    "Operator and nozzle must belong to the same station"
            );
        }
    }

    private void validateCashierForPayment(AppUser cashier, Transaction transaction) {

        if (cashier.getRole() != RoleType.CASHIER) {
            throw new BusinessRuleException("The selected user must have the CASHIER role");
        }
        if (cashier.getUserStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "The cashier must be ACTIVE to process a payment"
            );
        }

        Long transactionStationId = transaction
                .getNozzle()
                .getPump()
                .getStation()
                .getId();

        if (cashier.getStation() == null
                || !cashier.getStation().getId().equals(transactionStationId)) {

            throw new BusinessRuleException(
                    "Cashier and transaction must belong to the same station"
            );
        }

    }

    private void validateNozzleForStart(Nozzle nozzle) {

        if (nozzle.getNozzleStatus() != NozzleStatus.IDLE) {

            throw new BusinessRuleException("Nozzle must be IDLE before starting a transaction");
        }

        Pump pump = nozzle.getPump();

        if (pump == null) {
            throw new BusinessRuleException("Nozzle is not assigned to a pump");
        }

        if (pump.getPumpStatus() != PumpStatus.ACTIVE) {

            throw new BusinessRuleException("Pump must be ACTIVE before starting a transaction");
        }
    }

    private void validateTransactionCanBeCompleted(Transaction transaction) {

        if (transaction.getTransactionStatus()
                != TransactionStatus.IN_PROGRESS) {

            throw new BusinessRuleException(
                    "Only an in-progress transaction can be completed"
            );
        }

        if (transaction.getNozzle().getNozzleStatus()
                != NozzleStatus.FUELLING) {

            throw new BusinessRuleException(
                    "Nozzle must be FUELLING to complete the transaction"
            );
        }
    }
}