package com.innflow.dto;

import com.innflow.common.Enums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoomExceptionRequest {
    private Long id;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    private Long taskId;
    private Long cleanerId;

    @NotNull(message = "异常类型不能为空")
    private Enums.MaintenanceType type;

    @NotBlank(message = "异常描述不能为空")
    private String description;

    private String photoUrl;
}
