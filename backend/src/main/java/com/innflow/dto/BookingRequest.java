package com.innflow.dto;

import com.innflow.common.Enums;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class BookingRequest {
    private Long id;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotNull(message = "渠道不能为空")
    private Enums.Channel channel;

    private String guestName;
    private String guestPhone;
    private String idCard;

    @NotNull(message = "入住日期不能为空")
    private LocalDate checkInDate;

    @NotNull(message = "退房日期不能为空")
    private LocalDate checkOutDate;

    private Enums.BookingStatus status;

    @DecimalMin(value = "0", message = "金额不能为负")
    private BigDecimal totalAmount;

    private String note;

    private Boolean autoAssignCleaner = true;

    @AssertTrue(message = "退房日期必须晚于入住日期")
    public boolean isDateValid() {
        return checkInDate == null || checkOutDate == null || checkOutDate.isAfter(checkInDate);
    }
}
