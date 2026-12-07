package com.mypay.payment_service.dtos.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TopUpRequest {
    @NotNull(message = "Số tiền nạp không được để trống")
    @DecimalMin(value = "10000", message = "Số tiền nạp tối thiểu là 10,000 VND")
    private BigDecimal amount;

    // Trong thực tế sẽ có thêm bankCode, cardNumber... nhưng ở MVP ta mô phỏng nạp tiền thành công luôn
    private String note;
}
