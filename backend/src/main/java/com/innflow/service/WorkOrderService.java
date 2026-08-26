package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.common.Enums;
import com.innflow.dto.WorkOrderRequest;
import com.innflow.entity.RoomException;
import com.innflow.entity.WorkOrder;
import com.innflow.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private static final List<Enums.WorkOrderStatus> OPEN_STATUSES = Arrays.asList(
            Enums.WorkOrderStatus.PENDING,
            Enums.WorkOrderStatus.ASSIGNED,
            Enums.WorkOrderStatus.IN_PROGRESS
    );

    private final WorkOrderRepository workOrderRepository;

    @Transactional(readOnly = true)
    public List<WorkOrder> findAll(String status) {
        if (status != null && !status.isBlank()) {
            Enums.WorkOrderStatus s = Enums.WorkOrderStatus.valueOf(status);
            return workOrderRepository.findByStatusOrderByPriorityDescCreatedAtDesc(s);
        }
        return workOrderRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public WorkOrder findById(Long id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new BusinessException("工单不存在: " + id));
    }

    @Transactional(readOnly = true)
    public WorkOrder findByExceptionId(Long exceptionId) {
        return workOrderRepository.findByExceptionId(exceptionId).orElse(null);
    }

    @Transactional
    public WorkOrder create(WorkOrderRequest req) {
        WorkOrder wo = new WorkOrder();
        wo.setOrderNo(generateOrderNo());
        apply(wo, req);
        if (wo.getPriority() == null) {
            wo.setPriority(Enums.WorkOrderPriority.MEDIUM);
        }
        if (wo.getStatus() == null) {
            wo.setStatus(Enums.WorkOrderStatus.PENDING);
        }
        return workOrderRepository.save(wo);
    }

    @Transactional
    public WorkOrder update(Long id, WorkOrderRequest req) {
        WorkOrder wo = findById(id);
        apply(wo, req);
        return workOrderRepository.save(wo);
    }

    @Transactional
    public WorkOrder assign(Long id, String assignee, String contact) {
        WorkOrder wo = findById(id);
        wo.setAssignee(assignee);
        if (contact != null) {
            wo.setContact(contact);
        }
        if (wo.getStatus() == Enums.WorkOrderStatus.PENDING) {
            wo.setStatus(Enums.WorkOrderStatus.ASSIGNED);
        }
        return workOrderRepository.save(wo);
    }

    @Transactional
    public WorkOrder updateStatus(Long id, Enums.WorkOrderStatus status, String resolution) {
        WorkOrder wo = findById(id);
        wo.setStatus(status);
        if (resolution != null) {
            wo.setResolution(resolution);
        }
        if (status == Enums.WorkOrderStatus.COMPLETED) {
            wo.setCompletedAt(LocalDateTime.now());
        }
        return workOrderRepository.save(wo);
    }

    @Transactional
    public void delete(Long id) {
        workOrderRepository.deleteById(id);
    }

    @Transactional
    public WorkOrder createFromException(RoomException e, String roomName) {
        WorkOrder existing = workOrderRepository.findByExceptionId(e.getId()).orElse(null);
        if (existing != null) {
            return existing;
        }
        WorkOrder wo = new WorkOrder();
        wo.setOrderNo(generateOrderNo());
        wo.setExceptionId(e.getId());
        wo.setRoomId(e.getRoomId());
        wo.setType(e.getType());
        wo.setPhotoUrl(e.getPhotoUrl());
        wo.setReporterId(e.getCleanerId());
        wo.setPriority(priorityForType(e.getType()));
        wo.setStatus(Enums.WorkOrderStatus.PENDING);

        String title = typeLabel(e.getType()) + "维修 - " + (roomName != null ? roomName : "房间#" + e.getRoomId());
        wo.setTitle(title);
        wo.setDescription(e.getDescription());
        return workOrderRepository.save(wo);
    }

    private void apply(WorkOrder wo, WorkOrderRequest req) {
        if (req.getExceptionId() != null) wo.setExceptionId(req.getExceptionId());
        if (req.getRoomId() != null) wo.setRoomId(req.getRoomId());
        if (req.getTitle() != null) wo.setTitle(req.getTitle());
        if (req.getDescription() != null) wo.setDescription(req.getDescription());
        if (req.getType() != null) wo.setType(req.getType());
        if (req.getPhotoUrl() != null) wo.setPhotoUrl(req.getPhotoUrl());
        if (req.getPriority() != null) wo.setPriority(req.getPriority());
        if (req.getAssignee() != null) wo.setAssignee(req.getAssignee());
        if (req.getContact() != null) wo.setContact(req.getContact());
        if (req.getReporterId() != null) wo.setReporterId(req.getReporterId());
        if (req.getScheduledDate() != null) wo.setScheduledDate(req.getScheduledDate());
        if (req.getResolution() != null) wo.setResolution(req.getResolution());
        if (req.getStatus() != null) {
            wo.setStatus(req.getStatus());
            if (req.getStatus() == Enums.WorkOrderStatus.COMPLETED && wo.getCompletedAt() == null) {
                wo.setCompletedAt(LocalDateTime.now());
            }
        }
    }

    private Enums.WorkOrderPriority priorityForType(Enums.MaintenanceType type) {
        return switch (type) {
            case PLUMBING, ELECTRICAL -> Enums.WorkOrderPriority.HIGH;
            case APPLIANCE -> Enums.WorkOrderPriority.MEDIUM;
            case FURNITURE, CLEANLINESS -> Enums.WorkOrderPriority.LOW;
            default -> Enums.WorkOrderPriority.MEDIUM;
        };
    }

    private String typeLabel(Enums.MaintenanceType type) {
        return switch (type) {
            case PLUMBING -> "水管卫浴";
            case ELECTRICAL -> "电路电器";
            case FURNITURE -> "家具";
            case APPLIANCE -> "家电";
            case CLEANLINESS -> "清洁";
            default -> "其他";
        };
    }

    private String generateOrderNo() {
        String ts = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "WO" + ts + suffix;
    }
}
