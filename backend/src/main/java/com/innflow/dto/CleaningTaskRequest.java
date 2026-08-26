package com.innflow.dto;

import com.innflow.common.Enums;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CleaningTaskRequest {
    private Long id;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    private Long bookingId;
    private Long cleanerId;

    @NotNull(message = "计划日期不能为空")
    private LocalDate scheduledDate;

    private String notes;
    private Enums.CleaningTaskStatus status;
}
