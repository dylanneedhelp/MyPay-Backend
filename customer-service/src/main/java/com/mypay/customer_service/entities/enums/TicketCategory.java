package com.mypay.customer_service.entities.enums;

public enum TicketCategory {
    TRANSACTION_ISSUE,      // Khiếu nại giao dịch Nạp / Rút ví
    DISBURSEMENT_LOAN,      // Vấn đề giải ngân / Vay vốn
    EKYC_VERIFICATION,      // Khắc phục hồ sơ định danh eKYC
    INTEREST_AND_FEE,       // Thắc mắc lãi suất / Phí phạt
    ACCOUNT_SECURITY,       // Bảo mật tài khoản / Đăng nhập
    OTHER                   // Yêu cầu khác
}
