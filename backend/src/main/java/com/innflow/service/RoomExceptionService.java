package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.common.Enums;
import com.innflow.dto.RoomExceptionRequest;
import com.innflow.entity.Room;
import com.innflow.entity.RoomException;
import com.innflow.entity.WorkOrder;
import com.innflow.repository.RoomExceptionRepository;
import com.innflow.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomExceptionService {

    private final RoomExceptionRepository exceptionRepository;
    private final RoomRepository roomRepository;
    private final WorkOrderService workOrderService;

    @Transactional(readOnly = true)
    public List<RoomException> findAll() {
        return exceptionRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<RoomException> findByRoom(Long roomId) {
        return exceptionRepository.findByRoomIdOrderByCreatedAtDesc(roomId);
    }

    @Transactional(readOnly = true)
    public RoomException findById(Long id) {
        return exceptionRepository.findById(id)
                .orElseThrow(() -> new BusinessException("异常记录不存在: " + id));
    }

    @Transactional
    public RoomException create(RoomExceptionRequest req) {
        RoomException e = new RoomException();
        e.setRoomId(req.getRoomId());
        e.setTaskId(req.getTaskId());
        e.setCleanerId(req.getCleanerId());
        e.setType(req.getType());
        e.setDescription(req.getDescription());
        e.setPhotoUrl(req.getPhotoUrl());
        e.setStatus(Enums.ExceptionStatus.REPORTED);
        RoomException saved = exceptionRepository.save(e);

        String roomName = roomRepository.findById(req.getRoomId())
                .map(r -> r.getRoomNumber() + " " + r.getName())
                .orElse(null);
        WorkOrder wo = workOrderService.createFromException(saved, roomName);
        log.info("异常[{}]已自动生成维修工单[{}]", saved.getId(), wo.getOrderNo());

        return saved;
    }

    @Transactional
    public RoomException updateStatus(Long id, Enums.ExceptionStatus status, String resolution) {
        RoomException e = findById(id);
        e.setStatus(status);
        if (resolution != null) {
            e.setResolution(resolution);
        }
        if (status == Enums.ExceptionStatus.RESOLVED) {
            e.setResolvedAt(LocalDateTime.now());
            WorkOrder linked = workOrderService.findByExceptionId(id);
            if (linked != null && linked.getStatus() != Enums.WorkOrderStatus.COMPLETED
                    && linked.getStatus() != Enums.WorkOrderStatus.CANCELLED) {
                workOrderService.updateStatus(linked.getId(), Enums.WorkOrderStatus.COMPLETED, resolution);
            }
        }
        return exceptionRepository.save(e);
    }

    @Transactional
    public void delete(Long id) {
        exceptionRepository.deleteById(id);
    }
}
