package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.cashregistersession.CashRegisterCloseDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterOpenDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterSessionResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CashRegisterSessionService {
    CashRegisterSessionResponseDTO open(CashRegisterOpenDTO requestDTO);
    CashRegisterSessionResponseDTO close(Long sessionId, CashRegisterCloseDTO requestDTO);
    CashRegisterSessionResponseDTO findCurrent();
    Page<CashRegisterSessionResponseDTO> findMine(Pageable pageable);
    Page<CashRegisterSessionResponseDTO> findAllByStation(Long stationId, Pageable pageable);
}
