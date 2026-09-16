package com.aza.stationmanagement.service.interfaces;
import com.aza.stationmanagement.dto.supplier.*;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import java.util.List;
public interface SupplierService {
 SupplierResponseDTO create(SupplierRequestDTO dto); SupplierResponseDTO update(Long id,SupplierRequestDTO dto);
 SupplierResponseDTO changeStatus(Long id,SupplierStatus status); SupplierResponseDTO findById(Long id);
 List<SupplierResponseDTO> findAll(boolean activeOnly);
}
