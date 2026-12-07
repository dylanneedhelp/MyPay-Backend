package com.mypay.statistics_service.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;

// CODE MỚI THÊM: Document lưu thống kê khoản vay
@Document(indexName = "loan_stats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanStats {
    @Id
    private String loanId;

    @Field(type = FieldType.Keyword)
    private String status; // CREATED, APPRAISED, APPROVED, REJECTED

    @Field(type = FieldType.Double)
    private Double amount;

    @Field(type = FieldType.Keyword)
    private String customerId;
    
    @Field(type = FieldType.Keyword)
    private String actorId; // ID của Appraiser hoặc Approver

    @Field(type = FieldType.Integer)
    private Integer debtGroup; // 1: Tiêu chuẩn, 2: Cần chú ý, 3: Dưới tiêu chuẩn, 4: Nghi ngờ, 5: Mất vốn

    @Field(type = FieldType.Double)
    private Double outstandingPrincipal;

    @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd'T'HH:mm:ss.SSS || uuuu-MM-dd'T'HH:mm:ss || uuuu-MM-dd || epoch_millis")
    private LocalDateTime lastModifiedDate;
}
