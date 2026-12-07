package com.mypay.employee_service.entities;

// Định dạng kiểu dữ liệu của giá trị tham số cấu hình
public enum SettingValueType {
    CURRENCY,  // Tiền tệ (VND) - Số nguyên lớn
    PERCENT,   // Tỷ lệ phần trăm (0 - 100%)
    NUMBER,    // Số nguyên / Số thực đơn thuần
    BOOLEAN,   // Đúng / Sai (true / false)
    STRING     // Chuỗi văn bản
}
