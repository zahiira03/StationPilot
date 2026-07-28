package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.transaction.TransactionCompleteDTO;
import com.aza.stationmanagement.dto.transaction.TransactionPaymentDTO;
import com.aza.stationmanagement.dto.transaction.TransactionResponseDTO;
import com.aza.stationmanagement.dto.transaction.TransactionStartDTO;
import com.aza.stationmanagement.dto.transaction.TransactionSummaryResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.Transaction;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.entities.enums.PumpStatus;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.TransactionMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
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

    @Override
    @Transactional
    public TransactionResponseDTO start(
            TransactionStartDTO requestDTO
    ) {

        Nozzle nozzle = nozzleRepository
                .findById(requestDTO.getNozzleId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: "
                                        + requestDTO.getNozzleId()
                        )
                );

        AppUser operator = appUserRepository
                .findById(requestDTO.getOperatorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Operator not found with id: "
                                        + requestDTO.getOperatorId()
                        )
                );

        validateOperatorRole(operator);
        validateNozzleForStart(nozzle);

        boolean transactionAlreadyInProgress =
                transactionRepository
                        .existsByNozzleIdAndTransactionStatus(
                                nozzle.getId(),
                                TransactionStatus.IN_PROGRESS
                        );

        if (transactionAlreadyInProgress) {
            throw new ResourceAlreadyExistsException(
                    "A transaction is already in progress for nozzle "
                            + nozzle.getCode()
            );
        }

        Grade grade = nozzle.getGrade();

        if (grade == null) {
            throw new BusinessRuleException(
                    "Nozzle is not assigned to a grade"
            );
        }

        Tank tank = grade.getTank();

        if (tank == null) {
            throw new BusinessRuleException(
                    "Grade is not assigned to a tank"
            );
        }

        if (tank.getCurrentStock() <= 0.0) {
            throw new BusinessRuleException(
                    "The tank does not contain enough fuel to start a transaction"
            );
        }

        Transaction transaction =
                transactionMapper.toEntity(requestDTO);

        transaction.setNozzle(nozzle);
        transaction.setOperator(operator);
        transaction.setCashier(null);

        transaction.setTransactionType(
                requestDTO.getTransactionType()
        );

        /*
         * Le prix est mémorisé au démarrage.
         * Même si le prix du grade change plus tard,
         * cette transaction conservera son prix initial.
         */
        transaction.setUnitPrice(grade.getPricePerLiter());

        transaction.setVolume(0.0);
        transaction.setAmount(0.0);

        transaction.setTransactionStatus(
                TransactionStatus.IN_PROGRESS
        );

        transaction.setStartDate(LocalDateTime.now());
        transaction.setEndDate(null);

        transaction.setPaymentMethod(null);
        transaction.setPaid(false);

        nozzle.setNozzleStatus(NozzleStatus.FUELLING);

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        nozzleRepository.save(nozzle);

        return transactionMapper.toResponseDTO(
                savedTransaction
        );
    }

    @Override
    public TransactionResponseDTO findById(
            Long transactionId
    ) {

        Transaction transaction =
                findTransactionOrThrow(transactionId);

        return transactionMapper.toResponseDTO(transaction);
    }

    @Override
    public List<TransactionSummaryResponseDTO> findAll() {

        return transactionRepository
                .findAllByOrderByStartDateDesc()
                .stream()
                .map(transactionMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    public List<TransactionSummaryResponseDTO> findAllByNozzle(
            Long nozzleId
    ) {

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
    public TransactionResponseDTO complete(
            Long transactionId,
            TransactionCompleteDTO requestDTO
    ) {

        Transaction transaction =
                findTransactionOrThrow(transactionId);

        validateTransactionCanBeCompleted(transaction);

        Nozzle nozzle = transaction.getNozzle();
        Pump pump = nozzle.getPump();
        Grade grade = nozzle.getGrade();

        if (pump == null) {
            throw new BusinessRuleException(
                    "Nozzle is not assigned to a pump"
            );
        }

        if (grade == null) {
            throw new BusinessRuleException(
                    "Nozzle is not assigned to a grade"
            );
        }

        Tank tank = grade.getTank();

        if (tank == null) {
            throw new BusinessRuleException(
                    "Grade is not assigned to a tank"
            );
        }

        double distributedVolume =
                requestDTO.getVolume();

        if (Double.compare(
                tank.getCurrentStock(),
                distributedVolume
        ) < 0) {
            throw new BusinessRuleException(
                    "Insufficient fuel stock in the tank"
            );
        }

        double amount =
                distributedVolume
                        * transaction.getUnitPrice();

        transaction.setVolume(distributedVolume);
        transaction.setAmount(amount);
        transaction.setEndDate(LocalDateTime.now());

        transaction.setTransactionStatus(
                TransactionStatus.COMPLETED
        );

        nozzle.setTotalDispensedVolume(
                nozzle.getTotalDispensedVolume()
                        + distributedVolume
        );

        pump.setTotalDispensedVolume(
                pump.getTotalDispensedVolume()
                        + distributedVolume
        );

        tank.setCurrentStock(
                tank.getCurrentStock()
                        - distributedVolume
        );

        nozzle.setNozzleStatus(NozzleStatus.IDLE);

        Transaction updatedTransaction =
                transactionRepository.save(transaction);

        nozzleRepository.save(nozzle);
        pumpRepository.save(pump);
        tankRepository.save(tank);

        return transactionMapper.toResponseDTO(
                updatedTransaction
        );
    }

    @Override
    @Transactional
    public TransactionResponseDTO pay(
            Long transactionId,
            TransactionPaymentDTO requestDTO
    ) {

        Transaction transaction =
                findTransactionOrThrow(transactionId);

        if (transaction.getTransactionStatus()
                != TransactionStatus.COMPLETED) {

            throw new BusinessRuleException(
                    "Only a completed transaction can be paid"
            );
        }

        if (transaction.isPaid()) {
            throw new BusinessRuleException(
                    "Transaction is already paid"
            );
        }

        AppUser cashier = appUserRepository
                .findById(requestDTO.getCashierId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cashier not found with id: "
                                        + requestDTO.getCashierId()
                        )
                );

        validateCashierRole(cashier);

        transaction.setCashier(cashier);
        transaction.setPaymentMethod(
                requestDTO.getPaymentMethod()
        );
        transaction.setPaid(true);

        Transaction paidTransaction =
                transactionRepository.save(transaction);

        return transactionMapper.toResponseDTO(
                paidTransaction
        );
    }

    @Override
    @Transactional
    public TransactionResponseDTO cancel(
            Long transactionId
    ) {

        Transaction transaction =
                findTransactionOrThrow(transactionId);

        if (transaction.getTransactionStatus()
                != TransactionStatus.IN_PROGRESS) {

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

        transaction.setTransactionStatus(
                TransactionStatus.CANCELLED
        );

        transaction.setEndDate(LocalDateTime.now());

        /*
         * Aucune modification :
         * - du stock ;
         * - du volume du nozzle ;
         * - du volume de la pompe ;
         * - du montant.
         */
        transaction.setVolume(0.0);
        transaction.setAmount(0.0);

        nozzle.setNozzleStatus(NozzleStatus.IDLE);

        Transaction cancelledTransaction =
                transactionRepository.save(transaction);

        nozzleRepository.save(nozzle);

        return transactionMapper.toResponseDTO(
                cancelledTransaction
        );
    }

    private Transaction findTransactionOrThrow(
            Long transactionId
    ) {

        return transactionRepository
                .findById(transactionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Transaction not found with id: "
                                        + transactionId
                        )
                );
    }

    private void validateOperatorRole(
            AppUser operator
    ) {

        if (operator.getRole() != RoleType.OPERATOR) {
            throw new BusinessRuleException(
                    "The selected user must have the OPERATOR role"
            );
        }
    }

    private void validateCashierRole(
            AppUser cashier
    ) {

        if (cashier.getRole() != RoleType.CASHIER) {
            throw new BusinessRuleException(
                    "The selected user must have the CASHIER role"
            );
        }
    }

    private void validateNozzleForStart(
            Nozzle nozzle
    ) {

        if (nozzle.getNozzleStatus()
                != NozzleStatus.IDLE) {

            throw new BusinessRuleException(
                    "Nozzle must be IDLE before starting a transaction"
            );
        }

        Pump pump = nozzle.getPump();

        if (pump == null) {
            throw new BusinessRuleException(
                    "Nozzle is not assigned to a pump"
            );
        }

        if (pump.getPumpStatus()
                != PumpStatus.ACTIVE) {

            throw new BusinessRuleException(
                    "Pump must be ACTIVE before starting a transaction"
            );
        }
    }

    private void validateTransactionCanBeCompleted(
            Transaction transaction
    ) {

        if (transaction.getTransactionStatus()
                != TransactionStatus.IN_PROGRESS) {

            throw new BusinessRuleException(
                    "Only an in-progress transaction can be completed"
            );
        }

        if (transaction.isPaid()) {
            throw new BusinessRuleException(
                    "A paid transaction cannot be completed again"
            );
        }

        Nozzle nozzle = transaction.getNozzle();

        if (nozzle.getNozzleStatus()
                != NozzleStatus.FUELLING) {

            throw new BusinessRuleException(
                    "Nozzle must be FUELLING to complete the transaction"
            );
        }
    }
}