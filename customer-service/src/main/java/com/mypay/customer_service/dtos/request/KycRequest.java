package com.mypay.customer_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class KycRequest {
    @NotBlank(message = "Số CMND/CCCD không được để trống")
    private String idCardNumber;

    @NotNull(message = "Ảnh mặt trước không được để trống")
    private MultipartFile frontImage;

    @NotNull(message = "Ảnh mặt sau không được để trống")
    private MultipartFile backImage;

    private MultipartFile faceVideo;
}
