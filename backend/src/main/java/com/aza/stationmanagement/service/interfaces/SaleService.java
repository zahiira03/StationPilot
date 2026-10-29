package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.sale.SaleCheckoutDTO;
import com.aza.stationmanagement.dto.sale.SaleCreateDTO;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.enums.SaleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SaleService {
    SaleResponseDTO create(SaleCreateDTO requestDTO);
    SaleResponseDTO checkout(Long saleId, SaleCheckoutDTO requestDTO);
    SaleResponseDTO cancel(Long saleId);
    SaleResponseDTO findById(Long saleId);
    Page<SaleResponseDTO> findAllByStation(Long stationId, Pageable pageable);
    Page<SaleResponseDTO> findPaidBySession(Long sessionId, Pageable pageable);
    Page<SaleResponseDTO> findPaidBySession(Long sessionId, Pageable pageable,
            SaleType saleType);
}
