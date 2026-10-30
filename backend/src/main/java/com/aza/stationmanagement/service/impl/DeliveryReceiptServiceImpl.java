package com.aza.stationmanagement.service.impl;
import com.aza.stationmanagement.dto.delivery.*;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.DeliveryReceiptMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.DeliveryReceiptService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class DeliveryReceiptServiceImpl implements DeliveryReceiptService {
 private final com.aza.stationmanagement.service.AdministrativeAuditService audit;
 private final DeliveryReceiptRepository receiptRepository; private final ReceptionDetailRepository detailRepository;
 private final SupplierRepository supplierRepository; private final StationRepository stationRepository; private final TankRepository tankRepository;
 private final TankMeasureRepository measureRepository; private final StockMovementRepository movementRepository; private final AppUserRepository userRepository;
 private final AlertRepository alertRepository;
 private final DeliveryReceiptMapper mapper; private final CurrentUserService currentUser; private final AlertLifecycleService alertLifecycle;

 @Transactional public DeliveryReceiptResponseDTO create(DeliveryReceiptCreateDTO dto){
  currentUser.requireAnyRole("ADMIN"); Station station=stationRepository.findById(dto.getStationId()).orElseThrow(()->new ResourceNotFoundException("Station not found")); currentUser.requireSameStation(station.getId());
  Supplier supplier=supplierRepository.findById(dto.getSupplierId()).orElseThrow(()->new ResourceNotFoundException("Supplier not found"));
  if(supplier.getSupplierStatus()!=SupplierStatus.ACTIVE) throw new BusinessRuleException("Only an active supplier can be used for a new reception");
  String note=dto.getSupplierDeliveryNote().trim(); if(receiptRepository.existsBySupplierIdAndSupplierDeliveryNote(supplier.getId(),note)) throw new ResourceAlreadyExistsException("This supplier delivery note is already registered");
  DeliveryReceipt r=new DeliveryReceipt(); r.setCode("REC-"+UUID.randomUUID().toString().substring(0,8).toUpperCase()); r.setStation(station); r.setSupplier(supplier); r.setSupplierDeliveryNote(note);
  r.setTruckPlateNumber(dto.getTruckPlateNumber().trim().toUpperCase()); r.setTrailerNumber(trim(dto.getTrailerNumber())); r.setDriverName(trim(dto.getDriverName())); r.setArrivalAt(dto.getArrivalAt()); r.setRemarks(trim(dto.getRemarks()));
  r.setTolerancePercentage(station.getDeliveryTolerancePercentage()); r.setCreatedAt(LocalDateTime.now()); r.setCreatedBy(user()); r.setDeliveryStatus(DeliveryStatus.DRAFT);
  receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r);
 }
 @Transactional public DeliveryReceiptResponseDTO addDetail(Long receiptId,ReceptionDetailCreateDTO dto){
  currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(receiptId); requireStatus(r,DeliveryStatus.DRAFT); Tank t=tankRepository.findById(dto.getTankId()).orElseThrow(()->new ResourceNotFoundException("Tank not found"));
  access(r); if(!t.getStation().getId().equals(r.getStation().getId())) throw new BusinessRuleException("Tank and reception must belong to the same station");
  if(t.getOperationalStatus()==TankOperationalStatus.OUT_OF_SERVICE) throw new BusinessRuleException("An out-of-service tank cannot receive fuel");
  if(detailRepository.existsByDeliveryReceiptIdAndTankId(r.getId(),t.getId())) throw new ResourceAlreadyExistsException("This tank already has a line in the reception");
  ReceptionDetail d=new ReceptionDetail(); d.setDeliveryReceipt(r); d.setTank(t); d.setDocumentQuantity(dto.getDocumentQuantity()); d.setCompartmentNumber(trim(dto.getCompartmentNumber())); d.setRemarks(trim(dto.getRemarks())); d.setDetailStatus(ReceptionDetailStatus.PLANNED); detailRepository.save(d); r.getReceptionDetails().add(d); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_DETAIL_ADDED","DeliveryReceipt",r.getId()); return map(r);
 }
 @Transactional public DeliveryReceiptResponseDTO removeDetail(Long receiptId,Long detailId){ currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(receiptId); access(r); requireStatus(r,DeliveryStatus.DRAFT); ReceptionDetail d=detailRepository.findById(detailId).orElseThrow(()->new ResourceNotFoundException("Reception detail not found")); if(!d.getDeliveryReceipt().getId().equals(r.getId())) throw new BusinessRuleException("Line does not belong to this reception"); r.getReceptionDetails().remove(d); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_DETAIL_REMOVED","DeliveryReceipt",r.getId()); return map(r); }
 @Transactional public DeliveryReceiptResponseDTO start(Long id){ currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(id); access(r); requireStatus(r,DeliveryStatus.DRAFT); if(r.getReceptionDetails().isEmpty()) throw new BusinessRuleException("At least one reception line is required"); r.setDeliveryStatus(DeliveryStatus.IN_RECEPTION); r.setUnloadingStartedAt(LocalDateTime.now()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r); }
 @Transactional public DeliveryReceiptResponseDTO completeDetail(Long receiptId,Long detailId,ReceptionDetailCompleteDTO dto){
  currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(receiptId); access(r); requireStatus(r,DeliveryStatus.IN_RECEPTION);
  ReceptionDetail d=detailRepository.findById(detailId).orElseThrow(()->new ResourceNotFoundException("Reception detail not found")); if(!d.getDeliveryReceipt().getId().equals(r.getId())) throw new BusinessRuleException("Line does not belong to this reception");
  TankMeasure before=measure(dto.getBeforeMeasureId()), after=measure(dto.getAfterMeasureId()); if(!before.getTank().getId().equals(d.getTank().getId())||!after.getTank().getId().equals(d.getTank().getId())) throw new BusinessRuleException("Both measures must belong to the reception tank");
  if(!before.getMeasuredAt().isBefore(after.getMeasuredAt())) throw new BusinessRuleException("The before measure must precede the after measure");
  double received=after.getMeasuredStock()-before.getMeasuredStock(); if(received<=0) throw new BusinessRuleException("Measured received quantity must be positive");
  double difference=received-d.getDocumentQuantity(); double percentage=Math.abs(difference)/d.getDocumentQuantity()*100.0;
  d.setBeforeMeasure(before); d.setAfterMeasure(after); d.setMeterQuantity(dto.getMeterQuantity()); d.setMeasuredQuantity(received); d.setAcceptedQuantity(received); d.setDifferenceQuantity(difference); d.setDifferencePercentage(percentage); d.setWithinTolerance(percentage<=r.getTolerancePercentage()); d.setRemarks(trim(dto.getRemarks())); d.setDetailStatus(ReceptionDetailStatus.COMPLETED); detailRepository.save(d); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_DETAIL_COMPLETED","DeliveryReceipt",r.getId()); return map(r);
 }
 @Transactional public DeliveryReceiptResponseDTO reportIssue(Long id,String issue){ currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(id); access(r); if(r.getDeliveryStatus()!=DeliveryStatus.IN_RECEPTION&&r.getDeliveryStatus()!=DeliveryStatus.PENDING_VALIDATION) throw new BusinessRuleException("Issue can only be reported during an active reception"); r.setIssueReport(issue.trim()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r); }
 @Transactional public DeliveryReceiptResponseDTO submit(Long id){ currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=locked(id); access(r); requireStatus(r,DeliveryStatus.IN_RECEPTION); if(r.getReceptionDetails().stream().anyMatch(d->d.getDetailStatus()!=ReceptionDetailStatus.COMPLETED)) throw new BusinessRuleException("All reception lines must be completed"); if(r.getReceptionDetails().stream().anyMatch(d->Boolean.FALSE.equals(d.getWithinTolerance()))&&(r.getIssueReport()==null||r.getIssueReport().isBlank())) throw new BusinessRuleException("An issue report is required when tolerance is exceeded"); r.setDeliveryStatus(DeliveryStatus.PENDING_VALIDATION); r.setSubmittedAt(LocalDateTime.now()); r.setUnloadingEndedAt(LocalDateTime.now()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r); }
 @Transactional public DeliveryReceiptResponseDTO validate(Long id,String reason){
  currentUser.requireAnyRole("ADMIN"); DeliveryReceipt r=locked(id); access(r); if(r.getDeliveryStatus()==DeliveryStatus.VALIDATED) return map(r); requireStatus(r,DeliveryStatus.PENDING_VALIDATION); AppUser admin=user();
  List<ReceptionDetail> ordered=r.getReceptionDetails().stream().sorted(Comparator.comparing(d->d.getTank().getId())).toList(); Map<Long,Tank> tanks=new HashMap<>(); for(ReceptionDetail d:ordered){ Tank t=tankRepository.findWithLockById(d.getTank().getId()).orElseThrow(()->new ResourceNotFoundException("Tank not found")); tanks.put(t.getId(),t); validateLineAtApproval(d,t); }
  for(ReceptionDetail d:ordered){ Tank t=tanks.get(d.getTank().getId()); double before=t.getCurrentStock(), quantity=d.getAcceptedQuantity(), after=before+quantity; t.setCurrentStock(after); recalculate(t); tankRepository.save(t); alertLifecycle.synchronizeStockLevel(t); StockMovement m=new StockMovement(); m.setTank(t); m.setStation(r.getStation()); m.setPerformedBy(admin); m.setMovementType(StockMovementType.DELIVERY_RECEIPT); m.setQuantity(quantity); m.setStockBefore(before); m.setStockAfter(after); m.setOperationKey("DELIVERY-"+r.getId()+"-DETAIL-"+d.getId()); m.setReference(r.getSupplierDeliveryNote()); m.setReason(reason.trim()); m.setCreatedAt(LocalDateTime.now()); movementRepository.save(m); resolveReceptionMeasureAlert(d,admin); }
  r.setDeliveryStatus(DeliveryStatus.VALIDATED); r.setValidatedAt(LocalDateTime.now()); r.setValidatedBy(admin); r.setDecisionReason(reason.trim()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r);
 }
 @Transactional public DeliveryReceiptResponseDTO reject(Long id,String reason){ currentUser.requireAnyRole("ADMIN"); DeliveryReceipt r=locked(id); access(r); if(EnumSet.of(DeliveryStatus.VALIDATED,DeliveryStatus.REJECTED,DeliveryStatus.CANCELLED).contains(r.getDeliveryStatus())) throw new BusinessRuleException("Reception is already finalized"); r.setDeliveryStatus(DeliveryStatus.REJECTED); r.setRejectedAt(LocalDateTime.now()); r.setRejectedBy(user()); r.setDecisionReason(reason.trim()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r); }
 @Transactional public DeliveryReceiptResponseDTO cancel(Long id,String reason){ currentUser.requireAnyRole("ADMIN"); DeliveryReceipt r=locked(id); access(r); requireStatus(r,DeliveryStatus.DRAFT); r.setDeliveryStatus(DeliveryStatus.CANCELLED); r.setDecisionReason(reason.trim()); receiptRepository.save(r); audit.record(currentUser.userId(),r.getStation().getId(),"RECEPTION_"+r.getDeliveryStatus().name(),"DeliveryReceipt",r.getId()); return map(r); }
 public DeliveryReceiptResponseDTO findById(Long id){ currentUser.requireAnyRole("ADMIN","OPERATOR"); DeliveryReceipt r=receiptRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Reception not found")); access(r); return map(r); }
 public Page<DeliveryReceiptResponseDTO> findAllByStation(Long stationId,Pageable pageable){ currentUser.requireAnyRole("ADMIN","OPERATOR"); currentUser.requireSameStation(stationId); return receiptRepository.findAllByStationIdOrderByCreatedAtDesc(stationId,pageable).map(mapper::toResponseDTO); }
 private void validateLineAtApproval(ReceptionDetail d,Tank t){ if(d.getDetailStatus()!=ReceptionDetailStatus.COMPLETED) throw new BusinessRuleException("Reception line is incomplete"); if(d.getBeforeMeasure().getMeasureStatus()!=TankMeasureStatus.VALID||d.getAfterMeasure().getMeasureStatus()!=TankMeasureStatus.VALID) throw new BusinessRuleException("Reception measures must still be valid"); if(t.getOperationalStatus()==TankOperationalStatus.OUT_OF_SERVICE) throw new BusinessRuleException("Out-of-service tank cannot be validated"); if(t.getCurrentStock()+d.getAcceptedQuantity()>t.getUsableCapacity()) throw new BusinessRuleException("Reception exceeds usable capacity for tank "+t.getCode()); }
 private void resolveReceptionMeasureAlert(ReceptionDetail d,AppUser admin){ alertRepository.findFirstBySourceMeasureIdAndAlertStatusIn(d.getAfterMeasure().getId(),EnumSet.of(AlertStatus.OPEN,AlertStatus.ACKNOWLEDGED)).ifPresent(a->{ a.setAlertStatus(AlertStatus.RESOLVED); a.setResolvedAt(LocalDateTime.now()); a.setResolvedBy(admin); a.setResolutionComment("Résolution automatique : quantité intégrée par la réception "+d.getDeliveryReceipt().getCode()); alertRepository.save(a); }); }
 private TankMeasure measure(Long id){ TankMeasure m=measureRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Tank measure not found")); if(m.getMeasureStatus()!=TankMeasureStatus.VALID) throw new BusinessRuleException("Reception measure must be valid"); return m; }
 private DeliveryReceipt locked(Long id){ return receiptRepository.findWithLockById(id).orElseThrow(()->new ResourceNotFoundException("Reception not found")); }
 private void requireStatus(DeliveryReceipt r,DeliveryStatus status){ if(r.getDeliveryStatus()!=status) throw new BusinessRuleException("Expected reception status: "+status); }
 private void access(DeliveryReceipt r){ currentUser.requireSameStation(r.getStation().getId()); }
 private AppUser user(){ return userRepository.findById(currentUser.userId()).orElseThrow(()->new ResourceNotFoundException("Authenticated user not found")); }
 private DeliveryReceiptResponseDTO map(DeliveryReceipt r){ return mapper.toResponseDTO(r); }
 private String trim(String s){ return s==null||s.isBlank()?null:s.trim(); }
 private void recalculate(Tank t){ double s=t.getCurrentStock(); t.setStockLevel(s==0?TankStockLevel.EMPTY:s<=t.getMinimumOperationalStock()?TankStockLevel.UNAVAILABLE:s<=t.getCriticalLevel()?TankStockLevel.CRITICAL:s<=t.getMinimumAlertLevel()?TankStockLevel.LOW:TankStockLevel.NORMAL); }
}
