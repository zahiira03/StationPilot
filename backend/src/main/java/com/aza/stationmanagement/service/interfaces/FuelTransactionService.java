package com.aza.stationmanagement.service.interfaces;
import com.aza.stationmanagement.dto.fueltransaction.*;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import org.springframework.data.domain.*;
public interface FuelTransactionService {
 FuelTransactionResponseDTO create(FuelTransactionCreateDTO dto); FuelTransactionResponseDTO start(Long id);
 FuelTransactionResponseDTO complete(Long id,DispenseCompleteDTO dto); FuelTransactionResponseDTO cancel(Long id,String reason);
 FuelTransactionResponseDTO findById(Long id); Page<FuelTransactionResponseDTO> findAllByStation(Long stationId,Pageable pageable);
 Page<FuelTransactionResponseDTO> findAwaitingPaymentByStation(Long stationId,Pageable pageable);
 SaleResponseDTO pay(Long transactionId,FuelPaymentDTO dto); SaleResponseDTO reportUnpaid(Long transactionId,String reason); SaleResponseDTO confirmUnpaid(Long transactionId);
}
