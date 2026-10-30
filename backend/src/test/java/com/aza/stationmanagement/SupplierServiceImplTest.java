package com.aza.stationmanagement;
import com.aza.stationmanagement.dto.supplier.*;
import com.aza.stationmanagement.entities.Supplier;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.mapper.SupplierMapper;
import com.aza.stationmanagement.repository.SupplierRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.SupplierServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class SupplierServiceImplTest {
    @org.mockito.Mock com.aza.stationmanagement.service.AdministrativeAuditService audit;
 @Mock SupplierRepository repository; @Mock SupplierMapper mapper; @Mock CurrentUserService currentUser; @InjectMocks SupplierServiceImpl service;
 @Test void adminCreatesActiveSupplierWithNormalizedCode(){ SupplierRequestDTO dto=new SupplierRequestDTO(); dto.setCode(" sup-01 "); dto.setCompanyName(" Fuel Corp "); Supplier entity=new Supplier(); when(mapper.toEntity(dto)).thenReturn(entity); when(repository.save(entity)).thenReturn(entity); when(mapper.toResponseDTO(entity)).thenReturn(new SupplierResponseDTO()); service.create(dto); assertEquals("SUP-01",entity.getCode()); assertEquals(SupplierStatus.ACTIVE,entity.getSupplierStatus()); verify(currentUser).requireAnyRole("ADMIN"); }
 @Test void duplicateSupplierCodeIsRejected(){ SupplierRequestDTO dto=new SupplierRequestDTO(); dto.setCode("SUP-01"); dto.setCompanyName("Fuel Corp"); when(repository.existsByCode("SUP-01")).thenReturn(true); assertThrows(ResourceAlreadyExistsException.class,()->service.create(dto)); }
}
