package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.dto.MaintenanceRequest;
import com.innflow.entity.RoomMaintenance;
import com.innflow.repository.RoomMaintenanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final RoomMaintenanceRepository maintenanceRepository;

    @Transactional(readOnly = true)
    public List<RoomMaintenance> findAll() {
        return maintenanceRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<RoomMaintenance> findByRoom(Long roomId) {
        return maintenanceRepository.findByRoomId(roomId);
    }

    @Transactional
    public RoomMaintenance create(MaintenanceRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BusinessException("结束日期不能早于开始日期");
        }
        RoomMaintenance m = new RoomMaintenance();
        m.setRoomId(req.getRoomId());
        m.setStartDate(req.getStartDate());
        m.setEndDate(req.getEndDate());
        m.setReason(req.getReason());
        return maintenanceRepository.save(m);
    }

    @Transactional
    public void delete(Long id) {
        maintenanceRepository.deleteById(id);
    }
}
