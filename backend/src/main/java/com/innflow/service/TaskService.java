package com.innflow.service;

import com.innflow.dto.Mappers;
import com.innflow.exception.BusinessException;
import com.innflow.exception.NotFoundException;
import com.innflow.model.Booking;
import com.innflow.model.ChecklistItem;
import com.innflow.model.ChecklistRecord;
import com.innflow.model.Cleaner;
import com.innflow.model.CleaningTask;
import com.innflow.model.Room;
import com.innflow.model.TaskStatus;
import com.innflow.repository.ChecklistItemRepository;
import com.innflow.repository.ChecklistRecordRepository;
import com.innflow.repository.CleanerRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.RoomRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class TaskService {

    private final CleaningTaskRepository taskRepository;
    private final RoomRepository roomRepository;
    private final CleanerRepository cleanerRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final ChecklistRecordRepository checklistRecordRepository;

    public TaskService(CleaningTaskRepository taskRepository, RoomRepository roomRepository,
                       CleanerRepository cleanerRepository, ChecklistItemRepository checklistItemRepository,
                       ChecklistRecordRepository checklistRecordRepository) {
        this.taskRepository = taskRepository;
        this.roomRepository = roomRepository;
        this.cleanerRepository = cleanerRepository;
        this.checklistItemRepository = checklistItemRepository;
        this.checklistRecordRepository = checklistRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(LocalDate date, Long cleanerId, TaskStatus status,
                                          LocalDate start, LocalDate end) {
        Specification<CleaningTask> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (date != null) {
                predicates.add(cb.equal(root.get("taskDate"), date));
            }
            if (cleanerId != null) {
                predicates.add(cb.equal(root.get("cleaner").get("id"), cleanerId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (start != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("taskDate"), start));
            }
            if (end != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("taskDate"), end));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return taskRepository.findAll(spec).stream()
                .sorted(Comparator.comparing(CleaningTask::getTaskDate).thenComparing(CleaningTask::getId))
                .map(Mappers::toMap)
                .toList();
    }

    @Transactional
    public Map<String, Object> create(Long roomId, Long bookingId, LocalDate taskDate, String note) {
        if (taskDate == null) {
            throw new BusinessException("任务日期不能为空");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        CleaningTask task = new CleaningTask();
        task.setRoom(room);
        task.setTaskDate(taskDate);
        task.setNote(note);
        if (bookingId != null) {
            Booking booking = new Booking();
            booking.setId(bookingId);
            task.setBooking(booking);
        }
        task = taskRepository.save(task);
        generateRecords(task);
        autoAssign(task);
        return Mappers.toMap(taskRepository.save(task));
    }

    /**
     * 退房后自动生成清洁任务：当天该房已有未完成任务则不重复生成。
     */
    @Transactional
    public void createCheckoutTask(Booking booking) {
        LocalDate date = booking.getCheckOutDate();
        List<CleaningTask> existing = taskRepository.findByRoomIdAndTaskDateAndStatusNot(
                booking.getRoom().getId(), date, TaskStatus.DONE);
        if (!existing.isEmpty()) {
            return;
        }
        CleaningTask task = new CleaningTask();
        task.setRoom(booking.getRoom());
        task.setBooking(booking);
        task.setTaskDate(date);
        task.setNote("退房清洁");
        task = taskRepository.save(task);
        generateRecords(task);
        autoAssign(task);
        taskRepository.save(task);
    }

    @Transactional
    public Map<String, Object> assign(Long id, Long cleanerId) {
        CleaningTask task = getTask(id);
        if (task.getStatus() != TaskStatus.PENDING && task.getStatus() != TaskStatus.ASSIGNED) {
            throw new BusinessException("仅待分配/已分配任务可分配");
        }
        Cleaner cleaner = cleanerRepository.findById(cleanerId)
                .orElseThrow(() -> new NotFoundException("保洁员不存在"));
        task.setCleaner(cleaner);
        task.setStatus(TaskStatus.ASSIGNED);
        return Mappers.toMap(taskRepository.save(task));
    }

    @Transactional
    public Map<String, Object> start(Long id) {
        CleaningTask task = getTask(id);
        if (task.getStatus() != TaskStatus.ASSIGNED) {
            throw new BusinessException("仅已分配任务可开始清洁");
        }
        task.setStatus(TaskStatus.IN_PROGRESS);
        return Mappers.toMap(taskRepository.save(task));
    }

    @Transactional
    public Map<String, Object> complete(Long id) {
        CleaningTask task = getTask(id);
        if (task.getStatus() == TaskStatus.DONE) {
            throw new BusinessException("任务已完成");
        }
        List<ChecklistRecord> records = checklistRecordRepository.findByTaskIdOrderByItemSortOrderAscIdAsc(id);
        boolean allChecked = records.stream().allMatch(ChecklistRecord::isChecked);
        if (!allChecked) {
            throw new BusinessException("所有检查清单项均已勾选后才能完成任务");
        }
        task.setStatus(TaskStatus.DONE);
        return Mappers.toMap(taskRepository.save(task));
    }

    @Transactional
    public Map<String, Object> update(Long id, LocalDate taskDate, Long cleanerId, String note) {
        CleaningTask task = getTask(id);
        if (taskDate != null) {
            task.setTaskDate(taskDate);
        }
        if (cleanerId != null) {
            Cleaner cleaner = cleanerRepository.findById(cleanerId)
                    .orElseThrow(() -> new NotFoundException("保洁员不存在"));
            task.setCleaner(cleaner);
            if (task.getStatus() == TaskStatus.PENDING) {
                task.setStatus(TaskStatus.ASSIGNED);
            }
        }
        if (note != null) {
            task.setNote(note);
        }
        return Mappers.toMap(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> records(Long taskId) {
        getTask(taskId);
        return checklistRecordRepository.findByTaskIdOrderByItemSortOrderAscIdAsc(taskId).stream()
                .map(Mappers::toMap)
                .toList();
    }

    @Transactional
    public Map<String, Object> toggleRecord(Long taskId, Long recordId) {
        CleaningTask task = getTask(taskId);
        if (task.getStatus() == TaskStatus.DONE) {
            throw new BusinessException("任务已完成，禁止修改清单");
        }
        ChecklistRecord record = checklistRecordRepository.findByIdAndTaskId(recordId, taskId)
                .orElseThrow(() -> new NotFoundException("清单记录不存在"));
        record.setChecked(!record.isChecked());
        record.setCheckedAt(record.isChecked() ? LocalDateTime.now() : null);
        return Mappers.toMap(checklistRecordRepository.save(record));
    }

    private CleaningTask getTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("清洁任务不存在"));
    }

    private void generateRecords(CleaningTask task) {
        List<ChecklistItem> items = checklistItemRepository.findByRoomIdOrderBySortOrderAscIdAsc(task.getRoom().getId());
        for (ChecklistItem item : items) {
            checklistRecordRepository.save(new ChecklistRecord(task, item));
        }
    }

    /**
     * 自动分配：当天任务数最少的 active 保洁员，并列时取 id 最小；无保洁员则保持 PENDING。
     */
    private void autoAssign(CleaningTask task) {
        List<Cleaner> cleaners = cleanerRepository.findByActiveTrueOrderByIdAsc();
        if (cleaners.isEmpty()) {
            return;
        }
        Cleaner best = null;
        long bestCount = Long.MAX_VALUE;
        for (Cleaner cleaner : cleaners) {
            long count = taskRepository.countByCleanerIdAndTaskDate(cleaner.getId(), task.getTaskDate());
            if (count < bestCount) {
                bestCount = count;
                best = cleaner;
            }
        }
        task.setCleaner(best);
        task.setStatus(TaskStatus.ASSIGNED);
    }
}
