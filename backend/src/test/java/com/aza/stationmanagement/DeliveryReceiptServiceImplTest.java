package com.aza.stationmanagement;
import com.aza.stationmanagement.dto.delivery.*;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.mapper.DeliveryReceiptMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryReceiptServiceImplTest {
    @org.mockito.Mock com.aza.stationmanagement.service.AdministrativeAuditService audit;
 @Mock DeliveryReceiptRepository receiptRepository; @Mock ReceptionDetailRepository detailRepository;
 @Mock SupplierRepository supplierRepository; @Mock StationRepository stationRepository; @Mock TankRepository tankRepository;
 @Mock TankMeasureRepository measureRepository; @Mock StockMovementRepository movementRepository; @Mock AppUserRepository userRepository;
 @Mock AlertRepository alertRepository;
 @Mock DeliveryReceiptMapper mapper; @Mock CurrentUserService currentUser; @Mock AlertLifecycleService alertLifecycle;
 @InjectMocks DeliveryReceiptServiceImpl service;
 Station station; Supplier supplier; Grade grade; Tank tank; AppUser admin; DeliveryReceipt receipt; ReceptionDetail detail;
 @BeforeEach void setup(){
  station=new Station(); station.setId(1L); station.setDeliveryTolerancePercentage(.5);
  supplier=new Supplier(); supplier.setId(2L); supplier.setSupplierStatus(SupplierStatus.ACTIVE);
  grade=new Grade(); grade.setId(3L); grade.setName("Gasoil"); grade.setStation(station);
  tank=new Tank(); tank.setId(4L); tank.setCode("TK-1"); tank.setStation(station); tank.setGrade(grade); tank.setOperationalStatus(TankOperationalStatus.ACTIVE); tank.setCurrentStock(1000); tank.setUsableCapacity(10000); tank.setMinimumOperationalStock(100); tank.setCriticalLevel(200); tank.setMinimumAlertLevel(500);
  admin=new AppUser(); admin.setId(5L);
  receipt=new DeliveryReceipt(); receipt.setId(6L); receipt.setStation(station); receipt.setSupplier(supplier); receipt.setDeliveryStatus(DeliveryStatus.DRAFT); receipt.setTolerancePercentage(.5); receipt.setSupplierDeliveryNote("BL-1"); receipt.setReceptionDetails(new ArrayList<>());
  detail=new ReceptionDetail(); detail.setId(7L); detail.setDeliveryReceipt(receipt); detail.setTank(tank); detail.setDocumentQuantity(1000); detail.setDetailStatus(ReceptionDetailStatus.PLANNED); receipt.getReceptionDetails().add(detail);
  lenient().when(mapper.toResponseDTO(any())).thenReturn(new DeliveryReceiptResponseDTO());
 }
 @Test void adminCreatesReceiptWithStationToleranceSnapshot(){
  DeliveryReceiptCreateDTO dto=new DeliveryReceiptCreateDTO(); dto.setStationId(1L); dto.setSupplierId(2L); dto.setSupplierDeliveryNote(" BL-1 "); dto.setTruckPlateNumber(" ab-12 ");
  when(stationRepository.findById(1L)).thenReturn(Optional.of(station)); when(supplierRepository.findById(2L)).thenReturn(Optional.of(supplier)); when(currentUser.userId()).thenReturn(5L); when(userRepository.findById(5L)).thenReturn(Optional.of(admin)); when(receiptRepository.save(any())).thenAnswer(i->i.getArgument(0));
  service.create(dto); ArgumentCaptor<DeliveryReceipt> c=ArgumentCaptor.forClass(DeliveryReceipt.class); verify(receiptRepository).save(c.capture()); assertEquals(.5,c.getValue().getTolerancePercentage()); assertEquals(DeliveryStatus.DRAFT,c.getValue().getDeliveryStatus()); assertEquals("AB-12",c.getValue().getTruckPlateNumber());
 }
 @Test void startRequiresAtLeastOneLine(){ receipt.getReceptionDetails().clear(); when(receiptRepository.findWithLockById(6L)).thenReturn(Optional.of(receipt)); assertThrows(BusinessRuleException.class,()->service.start(6L)); }
 @Test void calculatesAcceptedQuantityOnlyFromTankMeasures(){
  receipt.setDeliveryStatus(DeliveryStatus.IN_RECEPTION); TankMeasure before=measure(10L,2000,LocalDateTime.now().minusHours(1)); TankMeasure after=measure(11L,2990,LocalDateTime.now());
  when(receiptRepository.findWithLockById(6L)).thenReturn(Optional.of(receipt)); when(detailRepository.findById(7L)).thenReturn(Optional.of(detail)); when(measureRepository.findById(10L)).thenReturn(Optional.of(before)); when(measureRepository.findById(11L)).thenReturn(Optional.of(after));
  ReceptionDetailCompleteDTO dto=new ReceptionDetailCompleteDTO(); dto.setBeforeMeasureId(10L); dto.setAfterMeasureId(11L); dto.setMeterQuantity(995.0); service.completeDetail(6L,7L,dto);
  assertEquals(990,detail.getAcceptedQuantity()); assertEquals(-10,detail.getDifferenceQuantity()); assertEquals(1.0,detail.getDifferencePercentage()); assertFalse(detail.getWithinTolerance());
 }
 @Test void submitRequiresIssueWhenPercentageToleranceExceeded(){ receipt.setDeliveryStatus(DeliveryStatus.IN_RECEPTION); detail.setDetailStatus(ReceptionDetailStatus.COMPLETED); detail.setWithinTolerance(false); when(receiptRepository.findWithLockById(6L)).thenReturn(Optional.of(receipt)); assertThrows(BusinessRuleException.class,()->service.submit(6L)); }
 @Test void adminValidationAddsAcceptedQuantityAndMovementAtomically(){
  receipt.setDeliveryStatus(DeliveryStatus.PENDING_VALIDATION); detail.setDetailStatus(ReceptionDetailStatus.COMPLETED); detail.setAcceptedQuantity(900.0); detail.setBeforeMeasure(measure(10L,1000,LocalDateTime.now().minusHours(1))); detail.setAfterMeasure(measure(11L,1900,LocalDateTime.now()));
  when(receiptRepository.findWithLockById(6L)).thenReturn(Optional.of(receipt)); when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(tank)); when(currentUser.userId()).thenReturn(5L); when(userRepository.findById(5L)).thenReturn(Optional.of(admin)); when(receiptRepository.save(receipt)).thenReturn(receipt);
  service.validate(6L,"Validated delivery"); assertEquals(1900,tank.getCurrentStock()); assertEquals(DeliveryStatus.VALIDATED,receipt.getDeliveryStatus()); verify(movementRepository).save(argThat(m->m.getMovementType()==StockMovementType.DELIVERY_RECEIPT&&m.getQuantity()==900));
 }
 @Test void validationRejectsCapacityOverflow(){ receipt.setDeliveryStatus(DeliveryStatus.PENDING_VALIDATION); tank.setCurrentStock(9500); detail.setDetailStatus(ReceptionDetailStatus.COMPLETED); detail.setAcceptedQuantity(600.0); detail.setBeforeMeasure(measure(10L,1000,LocalDateTime.now().minusHours(1))); detail.setAfterMeasure(measure(11L,1600,LocalDateTime.now())); when(receiptRepository.findWithLockById(6L)).thenReturn(Optional.of(receipt)); when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(tank)); when(currentUser.userId()).thenReturn(5L); when(userRepository.findById(5L)).thenReturn(Optional.of(admin)); assertThrows(BusinessRuleException.class,()->service.validate(6L,"Approval")); verify(movementRepository,never()).save(any()); }
 private TankMeasure measure(Long id,double stock,LocalDateTime at){ TankMeasure m=new TankMeasure(); m.setId(id); m.setTank(tank); m.setMeasuredStock(stock); m.setMeasuredAt(at); m.setMeasureStatus(TankMeasureStatus.VALID); return m; }
}
