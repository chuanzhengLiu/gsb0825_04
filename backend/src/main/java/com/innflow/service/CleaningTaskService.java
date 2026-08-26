package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.common.Enums;
import com.innflow.dto.CleaningTaskRequest;
import com.innflow.entity.Booking;
import com.innflow.entity.Cleaner;
import com.innflow.entity.CleaningTask;
import com.innflow.repository.CleanerRepository;
import com.innflow.repository.CleaningTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CleaningTaskService {

    private static final List<Enums.CleaningTaskStatus> ASSIGNED_STATUSES = Arrays.asList(
            Enums.CleaningTaskStatus.ASSIGNED,
            Enums.CleaningTaskStatus.IN_PROGRESS
    );

    private final CleaningTaskRepository taskRepository;
    private final CleanerRepository cleanerRepository;
    private final ChecklistService checklistService;

    @Transactional(readOnly = true)
    public List<CleaningTask> findAll() {
        return taskRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<CleaningTask> findByDateRange(LocalDate start, LocalDate end) {
        return taskRepository.findByScheduledDateBetween(start, end);
    }

    @Transactional(readOnly = true)
    public CleaningTask findById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new BusinessException("清洁任务不存在: " + id));
    }

    @Transactional(readOnly = true)
    public List<CleaningTask> findByBookingId(Long bookingId) {
        return taskRepository.findByBookingId(bookingId);
    }

    @Transactional
    public CleaningTask createTaskForBooking(Booking booking, boolean autoAssign) {
        LocalDate scheduledDate = booking.getCheckOutDate();

        List<CleaningTask> existing = taskRepository.findByRoomIdAndScheduledDate(
                booking.getRoomId(), scheduledDate);
        Optional<CleaningTask> sameBookingTask = existing.stream()
                .filter(t -> booking.getId().equals(t.getBookingId()))
                .findFirst();
        if (sameBookingTask.isPresent()) {
            return sameBookingTask.get();
        }

        CleaningTask task = new CleaningTask();
        task.setTaskNo(generateTaskNo());
        task.setRoomId(booking.getRoomId());
        task.setBookingId(booking.getId());
        task.setScheduledDate(scheduledDate);
        task.setStatus(Enums.CleaningTaskStatus.PENDING);
        task.setNotes("订单 " + booking.getOrderNo() + " 退房清洁");

        if (autoAssign) {
            Long cleanerId = pickCleanerByLoad(scheduledDate);
            if (cleanerId != null) {
                task.setCleanerId(cleanerId);
                task.setStatus(Enums.CleaningTaskStatus.ASSIGNED);
            }
        }

        CleaningTask saved = taskRepository.save(task);
        checklistService.initChecklistForTask(saved);
        return saved;
    }

    @Transactional
    public CleaningTask create(CleaningTaskRequest req) {
        CleaningTask task = new CleaningTask();
        task.setTaskNo(generateTaskNo());
        task.setRoomId(req.getRoomId());
        task.setBookingId(req.getBookingId());
        task.setCleanerId(req.getCleanerId());
        task.setScheduledDate(req.getScheduledDate());
        task.setNotes(req.getNotes());

        if (req.getStatus() != null) {
            task.setStatus(req.getStatus());
        } else if (req.getCleanerId() != null) {
            task.setStatus(Enums.CleaningTaskStatus.ASSIGNED);
        } else {
            task.setStatus(Enums.CleaningTaskStatus.PENDING);
        }

        CleaningTask saved = taskRepository.save(task);
        checklistService.initChecklistForTask(saved);
        return saved;
    }

    @Transactional
    public CleaningTask assign(Long taskId, Long cleanerId) {
        CleaningTask task = findById(taskId);
        if (cleanerId != null) {
            cleanerRepository.findById(cleanerId)
                    .orElseThrow(() -> new BusinessException("保洁员不存在: " + cleanerId));
        }
        task.setCleanerId(cleanerId);
        if (cleanerId != null && task.getStatus() == Enums.CleaningTaskStatus.PENDING) {
            task.setStatus(Enums.CleaningTaskStatus.ASSIGNED);
        } else if (cleanerId == null) {
            task.setStatus(Enums.CleaningTaskStatus.PENDING);
        }
        return taskRepository.save(task);
    }

    @Transactional
    public CleaningTask autoAssign(Long taskId) {
        CleaningTask task = findById(taskId);
        Long cleanerId = pickCleanerByLoad(task.getScheduledDate());
        if (cleanerId == null) {
            throw new BusinessException("暂无可用保洁员，请先添加保洁员");
        }
        task.setCleanerId(cleanerId);
        if (task.getStatus() == Enums.CleaningTaskStatus.PENDING) {
            task.setStatus(Enums.CleaningTaskStatus.ASSIGNED);
        }
        return taskRepository.save(task);
    }

    @Transactional
    public CleaningTask updateStatus(Long taskId, Enums.CleaningTaskStatus status) {
        CleaningTask task = findById(taskId);
        task.setStatus(status);
        if (status == Enums.CleaningTaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
            checklistService.markCompleteByTask(taskId);
        }
        return taskRepository.save(task);
    }

    @Transactional
    public CleaningTask reschedule(Long taskId, LocalDate newDate) {
        CleaningTask task = findById(taskId);
        task.setScheduledDate(newDate);
        return taskRepository.save(task);
    }

    @Transactional
    public void delete(Long id) {
        taskRepository.deleteById(id);
    }

    /**
     * 清洁任务自动分配算法：负载均衡。
     * 统计当日每位在职保洁员已分配/进行中的任务数量，选择任务最少者。
     * 若数量相同则按ID稳定排序，保证分配结果可预期。
     */
    Long pickCleanerByLoad(LocalDate date) {
        List<Cleaner> cleaners = cleanerRepository.findByActiveTrue();
        if (cleaners.isEmpty()) {
            return null;
        }

        List<Object[]> counts = taskRepository.countAssignedByCleanerOnDate(date, ASSIGNED_STATUSES);
        Map<Long, Long> loadMap = new HashMap<>();
        for (Object[] row : counts) {
            Long cleanerId = (Long) row[0];
            Long cnt = (Long) row[1];
            loadMap.put(cleanerId, cnt);
        }

        return cleaners.stream()
                .min(Comparator
                        .comparingLong((Cleaner c) -> loadMap.getOrDefault(c.getId(), 0L))
                        .thenComparing(Cleaner::getId))
                .map(Cleaner::getId)
                .orElse(null);
    }

    private String generateTaskNo() {
        String ts = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "CL" + ts + suffix;
    }
}
