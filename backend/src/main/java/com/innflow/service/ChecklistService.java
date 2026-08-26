package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.common.Enums;
import com.innflow.dto.ChecklistResponse;
import com.innflow.entity.*;
import com.innflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChecklistService {

    private final CleaningChecklistRepository checklistRepository;
    private final CleaningChecklistItemRepository checklistItemRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistItemRepository templateItemRepository;
    private final RoomRepository roomRepository;
    private final CleaningTaskRepository taskRepository;

    @Transactional
    public void initChecklistForTask(CleaningTask task) {
        if (checklistRepository.findByTaskId(task.getId()).isPresent()) {
            return;
        }

        Long templateId = resolveTemplateId(task.getRoomId());

        CleaningChecklist checklist = new CleaningChecklist();
        checklist.setTaskId(task.getId());
        checklist.setTemplateId(templateId);
        checklist.setCompleted(false);
        CleaningChecklist saved = checklistRepository.save(checklist);

        if (templateId != null) {
            List<ChecklistItem> items = templateItemRepository.findByTemplateIdOrderBySortOrderAsc(templateId);
            for (ChecklistItem item : items) {
                CleaningChecklistItem ci = new CleaningChecklistItem();
                ci.setChecklistId(saved.getId());
                ci.setItemId(item.getId());
                ci.setContent(item.getContent());
                ci.setChecked(false);
                ci.setSortOrder(item.getSortOrder());
                checklistItemRepository.save(ci);
            }
        }
    }

    @Transactional(readOnly = true)
    public ChecklistResponse getByTaskId(Long taskId) {
        CleaningChecklist checklist = checklistRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("该任务暂无检查清单"));
        List<CleaningChecklistItem> items =
                checklistItemRepository.findByChecklistIdOrderBySortOrderAsc(checklist.getId());

        ChecklistResponse resp = new ChecklistResponse();
        resp.setTaskId(taskId);
        resp.setChecklistId(checklist.getId());
        resp.setCompleted(checklist.getCompleted());
        resp.setCompletedAt(checklist.getCompletedAt() != null ? checklist.getCompletedAt().toString() : null);
        resp.setItems(items.stream().map(i -> {
            ChecklistResponse.Item item = new ChecklistResponse.Item();
            item.setId(i.getId());
            item.setContent(i.getContent());
            item.setChecked(i.getChecked());
            item.setCheckedAt(i.getCheckedAt() != null ? i.getCheckedAt().toString() : null);
            item.setSortOrder(i.getSortOrder());
            return item;
        }).toList());
        return resp;
    }

    @Transactional
    public ChecklistResponse toggleItem(Long itemId, boolean checked) {
        CleaningChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> new BusinessException("检查项不存在: " + itemId));
        item.setChecked(checked);
        item.setCheckedAt(checked ? LocalDateTime.now() : null);
        checklistItemRepository.save(item);

        CleaningChecklist checklist = checklistRepository.findById(item.getChecklistId())
                .orElseThrow(() -> new BusinessException("检查清单不存在"));
        List<CleaningChecklistItem> all =
                checklistItemRepository.findByChecklistIdOrderBySortOrderAsc(checklist.getId());
        boolean allChecked = !all.isEmpty() && all.stream().allMatch(CleaningChecklistItem::getChecked);
        checklist.setCompleted(allChecked);
        checklist.setCompletedAt(allChecked ? LocalDateTime.now() : null);
        checklistRepository.save(checklist);

        if (allChecked) {
            taskRepository.findById(checklist.getTaskId()).ifPresent(task -> {
                if (task.getStatus() == Enums.CleaningTaskStatus.IN_PROGRESS
                        || task.getStatus() == Enums.CleaningTaskStatus.ASSIGNED) {
                    task.setStatus(Enums.CleaningTaskStatus.COMPLETED);
                    task.setCompletedAt(LocalDateTime.now());
                    taskRepository.save(task);
                }
            });
        }

        return getByTaskId(checklist.getTaskId());
    }

    @Transactional
    public void markCompleteByTask(Long taskId) {
        checklistRepository.findByTaskId(taskId).ifPresent(checklist -> {
            checklist.setCompleted(true);
            checklist.setCompletedAt(LocalDateTime.now());
            checklistRepository.save(checklist);
            checklistItemRepository.findByChecklistIdOrderBySortOrderAsc(checklist.getId())
                    .forEach(i -> {
                        if (!i.getChecked()) {
                            i.setChecked(true);
                            i.setCheckedAt(LocalDateTime.now());
                            checklistItemRepository.save(i);
                        }
                    });
        });
    }

    private Long resolveTemplateId(Long roomId) {
        return roomRepository.findById(roomId).map(Room::getChecklistTemplateId).orElse(null);
    }
}
