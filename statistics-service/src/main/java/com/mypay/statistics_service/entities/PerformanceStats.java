package com.mypay.statistics_service.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;

// CODE MỚI THÊM: Document lưu log năng suất làm việc của Appraiser, Approver, Accountant
@Document(indexName = "performance_stats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceStats {
    @Id
    private String id; // ID của log event

    @Field(type = FieldType.Keyword)
    private String employeeId;

    @Field(type = FieldType.Keyword)
    private String role; // APPRAISER, APPROVER, ACCOUNTANT

    @Field(type = FieldType.Keyword)
    private String actionType; // e.g., APPRAISED_LOAN, APPROVED_LOAN, PAID_SALARY

    @Field(type = FieldType.Keyword)
    private String referenceId; // ID khoản vay hoặc ID bảng lương

    @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd'T'HH:mm:ss.SSS || uuuu-MM-dd'T'HH:mm:ss || uuuu-MM-dd || epoch_millis")
    private LocalDateTime actionDate;
}
