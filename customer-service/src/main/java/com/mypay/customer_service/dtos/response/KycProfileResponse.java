package com.mypay.customer_service.dtos.response;

import com.mypay.customer_service.entities.Customer;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.time.LocalDateTime;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KycProfileResponse implements Serializable {
    String id;
    String idCardNumber;
    String frontImageUrl;
    String backImageUrl;
    String faceVideoUrl;
    String status;
    String rejectionReason;
    LocalDateTime verifiedAt;
    LocalDateTime submitAt;
    String reviewedBy;
    String reviewerName;
}
