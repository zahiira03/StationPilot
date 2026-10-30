package com.aza.stationmanagement.service.impl;
import com.aza.stationmanagement.dto.supplier.*;
import com.aza.stationmanagement.entities.Supplier;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.SupplierMapper;
import com.aza.stationmanagement.repository.SupplierRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class SupplierServiceImpl implements SupplierService {
 private final com.aza.stationmanagement.service.AdministrativeAuditService audit;
 private final SupplierRepository repository; private final SupplierMapper mapper; private final CurrentUserService currentUser;
 @Transactional public SupplierResponseDTO create(SupplierRequestDTO dto){
  currentUser.requireAnyRole("ADMIN"); String code=normalizeIdentifier(dto.getCode());
  if(repository.existsByCode(code)) throw new ResourceAlreadyExistsException("Supplier code already exists: "+code);
  Supplier s=mapper.toEntity(dto); s.setCode(code); s.setCompanyName(dto.getCompanyName().trim()); s.setSupplierStatus(SupplierStatus.ACTIVE);
  repository.save(s); audit.record(currentUser.userId(),currentUser.stationId(),"SUPPLIER_CREATED","Supplier",s.getId()); return mapper.toResponseDTO(s);
 }
 @Transactional public SupplierResponseDTO update(Long id,SupplierRequestDTO dto){
  currentUser.requireAnyRole("ADMIN"); Supplier s=require(id); String code=normalizeIdentifier(dto.getCode());
  if(repository.existsByCodeAndIdNot(code,id)) throw new ResourceAlreadyExistsException("Supplier code already exists: "+code);
  mapper.update(dto,s); s.setCode(code); s.setCompanyName(dto.getCompanyName().trim()); repository.save(s); audit.record(currentUser.userId(),currentUser.stationId(),"SUPPLIER_UPDATED","Supplier",s.getId()); return mapper.toResponseDTO(s);
 }
 @Transactional public SupplierResponseDTO changeStatus(Long id,SupplierStatus status){ currentUser.requireAnyRole("ADMIN"); Supplier s=require(id); s.setSupplierStatus(status); repository.save(s); audit.record(currentUser.userId(),currentUser.stationId(),"SUPPLIER_STATUS_CHANGED","Supplier",s.getId()); return mapper.toResponseDTO(s); }
 public SupplierResponseDTO findById(Long id){ currentUser.requireAnyRole("ADMIN","OPERATOR"); return mapper.toResponseDTO(require(id)); }
 public List<SupplierResponseDTO> findAll(boolean activeOnly){ currentUser.requireAnyRole("ADMIN","OPERATOR"); List<Supplier> list=activeOnly?repository.findAllBySupplierStatusOrderByCompanyNameAsc(SupplierStatus.ACTIVE):repository.findAllByOrderByCompanyNameAsc(); return list.stream().map(mapper::toResponseDTO).toList(); }
 private Supplier require(Long id){ return repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Supplier not found with id: "+id)); }
}
