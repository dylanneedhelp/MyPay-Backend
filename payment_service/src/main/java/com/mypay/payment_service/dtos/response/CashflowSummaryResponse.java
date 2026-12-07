package com.mypay.payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashflowSummaryResponse {
    @Builder.Default
    private long totalTransactions = 0;
    @Builder.Default
    private BigDecimal totalDisbursed = BigDecimal.ZERO;  // Tổng giải ngân
    @Builder.Default
    private BigDecimal totalRepaid = BigDecimal.ZERO;     // Tổng thu hồi gốc
    @Builder.Default
    private BigDecimal totalTopUp = BigDecimal.ZERO;      // Tổng nạp tiền
    @Builder.Default
    private BigDecimal totalWithdraw = BigDecimal.ZERO;   // Tổng rút tiền
    @Builder.Default
    private BigDecimal totalFeeRevenue = BigDecimal.ZERO; // Tổng thu phí & lãi
    @Builder.Default
    private BigDecimal loanFundBalance = BigDecimal.ZERO; // Số dư khả dụng của quỹ cho vay
    @Builder.Default
    private BigDecimal revenueAccountBalance = BigDecimal.ZERO; // Số dư tài khoản doanh thu
    @Builder.Default
    private BigDecimal payrollFundBalance = BigDecimal.ZERO; // Số dư quỹ chi phí vận hành & trả lương
    private String fundStatus; // SAFE, WARNING, DANGER

    // Biểu đồ Sparklines chuỗi thời gian 7 ngày gần nhất (Dữ liệu thực tế từ Database)
    private java.util.List<Double> feeRevenueTrend;       // LỢI NHUẬN GHI NHẬN
    private java.util.List<Double> loanFundBalanceTrend;  // Số dư Quỹ Cho Vay
    private java.util.List<Double> payrollFundBalanceTrend;// Số dư Quỹ Lương
    private java.util.List<Double> transactionsTrend;     // Tổng giao dịch
    private java.util.List<Double> topUpTrend;            // Tổng nạp ví
    private java.util.List<Double> disbursedTrend;        // Tổng vốn giải ngân
    private java.util.List<Double> repaidTrend;           // Tổng thu hồi nợ
}
