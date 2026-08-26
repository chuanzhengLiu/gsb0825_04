package com.innflow.dto;

import com.innflow.common.Enums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

@Data
public class WorkOrderRequest {
    private Long id;
    private Long exceptionId;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "描述不能为空")
    private String description;

    @NotNull(message = "类型不能为空")
    private Enums.MaintenanceType type;

    private String photoUrl;
    private Enums.WorkOrderPriority priority;
    private String assignee;
    private String contact;
    private Long reporterId;
    private LocalDate scheduledDate;
    private Enums.WorkOrderStatus status;
    private String resolution;
}
