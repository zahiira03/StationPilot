package com.aza.stationmanagement.mapper;
import com.aza.stationmanagement.dto.fueltransaction.FuelTransactionResponseDTO;
import com.aza.stationmanagement.entities.Transaction;
import org.mapstruct.*;
@Mapper(componentModel="spring")
public interface FuelTransactionMapper {
 @Mapping(target="nozzleId",source="nozzle.id") @Mapping(target="nozzleCode",source="nozzle.code")
 @Mapping(target="pumpId",source="nozzle.pump.id") @Mapping(target="pumpCode",source="nozzle.pump.code")
 @Mapping(target="tankId",source="nozzle.tank.id") @Mapping(target="tankCode",source="nozzle.tank.code")
 @Mapping(target="gradeId",source="nozzle.tank.grade.id") @Mapping(target="gradeName",source="nozzle.tank.grade.name")
 @Mapping(target="operatorId",source="operator.id") @Mapping(target="saleId",source="sale.id")
 @Mapping(target="operatorName",source="operator.username") @Mapping(target="saleReference",source="sale.reference")
 @Mapping(target="saleStatus",source="sale.status") @Mapping(target="amountPaid",source="sale.amountPaid")
 FuelTransactionResponseDTO toResponseDTO(Transaction transaction);
}
