package com.aza.stationmanagement.service.interfaces;
import com.aza.stationmanagement.dto.delivery.*;
import org.springframework.data.domain.*;
public interface DeliveryReceiptService {
 DeliveryReceiptResponseDTO create(DeliveryReceiptCreateDTO dto);
 DeliveryReceiptResponseDTO addDetail(Long receiptId,ReceptionDetailCreateDTO dto);
 DeliveryReceiptResponseDTO removeDetail(Long receiptId,Long detailId);
 DeliveryReceiptResponseDTO start(Long receiptId);
 DeliveryReceiptResponseDTO completeDetail(Long receiptId,Long detailId,ReceptionDetailCompleteDTO dto);
 DeliveryReceiptResponseDTO reportIssue(Long receiptId,String issue);
 DeliveryReceiptResponseDTO submit(Long receiptId);
 DeliveryReceiptResponseDTO validate(Long receiptId,String reason);
 DeliveryReceiptResponseDTO reject(Long receiptId,String reason);
 DeliveryReceiptResponseDTO cancel(Long receiptId,String reason);
 DeliveryReceiptResponseDTO findById(Long receiptId);
 Page<DeliveryReceiptResponseDTO> findAllByStation(Long stationId,Pageable pageable);
}
