package com.mypay.customer_service.entities.enums;

public enum TicketStatus {
    OPEN,           // Mới tạo, chờ tiếp nhận
    IN_PROGRESS,    // Đang được nhân viên hỗ trợ xử lý
    RESOLVED,       // Đã giải quyết xong (có biên bản giải quyết)
    CLOSED          // Đã đóng hoàn tất
}
