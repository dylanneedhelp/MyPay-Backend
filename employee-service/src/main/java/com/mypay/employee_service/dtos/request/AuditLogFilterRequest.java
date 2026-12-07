package com.mypay.employee_service.dtos.request;

import lombok.*;

// DTO tiêu chí tìm kiếm và phân trang nhật ký kiểm toán
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogFilterRequest {
    private String actorUsername;
    private String action;
    private String targetEntity;
    private String keyword;
    
    @Builder.Default
    private int page = 0;
    
    @Builder.Default
    private int size = 20;
}
