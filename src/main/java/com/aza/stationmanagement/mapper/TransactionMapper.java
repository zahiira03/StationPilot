package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.transaction.TransactionResponseDTO;
import com.aza.stationmanagement.dto.transaction.TransactionStartDTO;
import com.aza.stationmanagement.dto.transaction.TransactionSummaryResponseDTO;
import com.aza.stationmanagement.entities.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface TransactionMapper {


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "paymentMethod", ignore = true)
    @Mapping(target = "unitPrice", ignore = true)
    @Mapping(target = "amount", ignore = true)
    @Mapping(target = "volume", ignore = true)
    @Mapping(target = "transactionStatus", ignore = true)
    @Mapping(target = "startDate", ignore = true)
    @Mapping(target = "endDate", ignore = true)
    @Mapping(target = "paid", ignore = true)
    @Mapping(target = "nozzle", ignore = true)
    @Mapping(target = "operator", ignore = true)
    @Mapping(target = "cashier", ignore = true)
    Transaction toEntity(TransactionStartDTO requestDTO);


     //Réponse détaillée.

    @Mapping(target = "nozzleId", source = "nozzle.id")
    @Mapping(target = "nozzleCode", source = "nozzle.code")

    @Mapping(target = "pumpId", source = "nozzle.pump.id")
    @Mapping(target = "pumpCode", source = "nozzle.pump.code")

    @Mapping(target = "gradeId", source = "nozzle.grade.id")
    @Mapping(target = "gradeCode", source = "nozzle.grade.code")
    @Mapping(target = "gradeName", source = "nozzle.grade.name")

    @Mapping(target = "tankId", source = "nozzle.grade.tank.id")
    @Mapping(target = "tankCode", source = "nozzle.grade.tank.code")

    @Mapping(
            target = "stationId",
            source = "nozzle.pump.station.id"
    )
    @Mapping(
            target = "stationCode",
            source = "nozzle.pump.station.code"
    )
    @Mapping(
            target = "stationName",
            source = "nozzle.pump.station.name"
    )

    @Mapping(target = "operatorId", source = "operator.id")
    @Mapping(target = "operatorCode", source = "operator.code")
    @Mapping(
            target = "operatorFirstName",
            source = "operator.firstName"
    )
    @Mapping(
            target = "operatorLastName",
            source = "operator.lastName"
    )

    @Mapping(target = "cashierId", source = "cashier.id")
    @Mapping(target = "cashierCode", source = "cashier.code")
    @Mapping(
            target = "cashierFirstName",
            source = "cashier.firstName"
    )
    @Mapping(
            target = "cashierLastName",
            source = "cashier.lastName"
    )
    TransactionResponseDTO toResponseDTO(Transaction transaction);


    @Mapping(target = "nozzleCode", source = "nozzle.code")
    @Mapping(target = "pumpCode", source = "nozzle.pump.code")
    @Mapping(target = "gradeCode", source = "nozzle.grade.code")
    TransactionSummaryResponseDTO toSummaryResponseDTO(
            Transaction transaction
    );
}