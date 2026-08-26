package com.innflow.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class GuestRequest {
    private Long id;
    private Long bookingId;

    @NotBlank(message = "姓名不能为空")
    private String name;

    private String phone;
    private String idCard;
    private String gender;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private String note;
}
