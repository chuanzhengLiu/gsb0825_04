package com.innflow.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChecklistResponse {
    private Long taskId;
    private Long checklistId;
    private boolean completed;
    private String completedAt;
    private List<Item> items;

    @Data
    public static class Item {
        private Long id;
        private String content;
        private boolean checked;
        private String checkedAt;
        private int sortOrder;
    }
}
