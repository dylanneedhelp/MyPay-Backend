package com.mypay.employee_service.entities;

// Phân nhóm các tham số cấu hình nghiệp vụ trong hệ thống MyPay
public enum SettingGroup {
    WALLET,        // Hạn mức ví & giao dịch nạp / rút
    LOAN,          // Hạn mức tín dụng & phân hạng điểm vay
    FEE_PENALTY,   // Biểu phí dịch vụ & phạt chậm trả
    FUND_ALERT,    // Ngưỡng cảnh báo an toàn thanh khoản Quỹ
    MAINTENANCE    // Trạng thái bảo trì hệ thống / cổng thanh toán
}
