package com.innflow.controller;

import com.innflow.exception.NotFoundException;
import com.innflow.model.ChecklistItem;
import com.innflow.model.Room;
import com.innflow.repository.ChecklistItemRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ChecklistController {

    private final ChecklistItemRepository checklistItemRepository;
    private final RoomRepository roomRepository;

    public ChecklistController(ChecklistItemRepository checklistItemRepository, RoomRepository roomRepository) {
        this.checklistItemRepository = checklistItemRepository;
        this.roomRepository = roomRepository;
    }

    @GetMapping("/api/rooms/{id}/checklist")
    public List<Map<String, Object>> list(@PathVariable Long id) {
        if (!roomRepository.existsById(id)) {
            throw new NotFoundException("房间不存在");
        }
        return checklistItemRepository.findByRoomIdOrderBySortOrderAscIdAsc(id).stream()
                .map(item -> Map.<String, Object>of(
                        "id", item.getId(),
                        "roomId", id,
                        "content", item.getContent(),
                        "sortOrder", item.getSortOrder()))
                .toList();
    }

    @PostMapping("/api/rooms/{id}/checklist")
    public Map<String, Object> create(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        String content = body.get("content") == null ? null : body.get("content").toString();
        Integer sortOrder = body.get("sortOrder") == null ? 0 : Integer.valueOf(body.get("sortOrder").toString());
        ChecklistItem item = checklistItemRepository.save(new ChecklistItem(room, content, sortOrder));
        return Map.of(
                "id", item.getId(),
                "roomId", id,
                "content", item.getContent(),
                "sortOrder", item.getSortOrder());
    }

    @DeleteMapping("/api/checklist-items/{id}")
    public void delete(@PathVariable Long id) {
        if (!checklistItemRepository.existsById(id)) {
            throw new NotFoundException("清单项不存在");
        }
        checklistItemRepository.deleteById(id);
    }
}
