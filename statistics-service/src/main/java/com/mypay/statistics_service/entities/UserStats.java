package com.mypay.statistics_service.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;

// CODE MỚI THÊM: Document lưu thống kê lượng user đăng ký mới
@Document(indexName = "user_stats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStats {
    @Id
    private String id; // Có thể lấy user id

    @Field(type = FieldType.Keyword)
    private String username;

    @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd'T'HH:mm:ss.SSS || uuuu-MM-dd'T'HH:mm:ss || uuuu-MM-dd || epoch_millis")
    private LocalDateTime registrationDate;
    
    @Field(type = FieldType.Keyword)
    private String role;
}
