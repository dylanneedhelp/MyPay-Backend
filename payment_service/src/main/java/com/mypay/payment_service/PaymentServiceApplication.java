package com.mypay.payment_service;

import com.mypay.payment_service.entities.SystemAccount;
import com.mypay.payment_service.entities.Transaction;
import com.mypay.payment_service.repositories.SystemAccountRepository;
import com.mypay.payment_service.repositories.TransactionRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EnableFeignClients
@SpringBootApplication
@EnableCaching
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}

	@Bean
	ApplicationRunner dataSeeding(SystemAccountRepository systemAccountRepository,
	                              TransactionRepository transactionRepository) {
		return args -> {
			// 1. Khởi tạo 3 Quỹ hệ thống
			SystemAccount loanFund = systemAccountRepository.findByAccountCode("LOAN_FUND");
			if (loanFund == null) {
				loanFund = systemAccountRepository.save(SystemAccount.builder()
						.accountCode("LOAN_FUND")
						.accountName("Quỹ Giải Ngân Cho Vay")
						.balance(new BigDecimal("9865000000.00")) // 10 tỷ - 150M giải ngân + 15M thu hồi gốc nợ
						.currency("VND")
						.build());
				System.out.println(">>> Đã tạo thành công quỹ giải ngân");
			}

			SystemAccount revenueAcc = systemAccountRepository.findByAccountCode("REVENUE_ACCOUNT");
			if (revenueAcc == null) {
				revenueAcc = systemAccountRepository.save(SystemAccount.builder()
						.accountCode("REVENUE_ACCOUNT")
						.accountName("Tài Khoản Thu Phí & Doanh Thu")
						.balance(new BigDecimal("50500000.00")) // 50M gốc + 500k lãi thu từ 2 kỳ trả nợ
						.currency("VND")
						.build());
				System.out.println(">>> Đã tạo thành công tài khoản doanh thu");
			}

			SystemAccount payrollFund = systemAccountRepository.findByAccountCode("PAYROLL_FUND");
			if (payrollFund == null) {
				payrollFund = systemAccountRepository.save(SystemAccount.builder()
						.accountCode("PAYROLL_FUND")
						.accountName("Quỹ Chi Phí Vận Hành & Trả Lương")
						.balance(new BigDecimal("1948512727.00")) // 2 tỷ - 51,487,273đ lương T8
						.currency("VND")
						.build());
				System.out.println(">>> Đã tạo thành công quỹ chi phí vận hành & trả lương");
			}

			// 2. Nạp 10 Giao dịch sổ cái thực tế
			if (transactionRepository.count() == 0) {
				transactionRepository.saveAll(List.of(
						// Giao dịch 1-5: Giải ngân 5 khoản vay
						Transaction.builder()
								.referenceId("LOAN-001")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-001")
								.amount(new BigDecimal("20000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("LOAN_DISBURSEMENT")
								.status("SUCCESS")
								.message("Giải ngân khoản vay LOAN-001 thành công vào ví khách hàng")
								.createdAt(LocalDateTime.now().minusMonths(2))
								.preBalance(new BigDecimal("10000000000"))
								.postBalance(new BigDecimal("9980000000"))
								.build(),
						Transaction.builder()
								.referenceId("LOAN-002")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-002")
								.amount(new BigDecimal("50000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("LOAN_DISBURSEMENT")
								.status("SUCCESS")
								.message("Giải ngân khoản vay LOAN-002 thành công vào ví khách hàng")
								.createdAt(LocalDateTime.now().minusMonths(3))
								.preBalance(new BigDecimal("9980000000"))
								.postBalance(new BigDecimal("9930000000"))
								.build(),
						Transaction.builder()
								.referenceId("LOAN-003")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-003")
								.amount(new BigDecimal("30000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("LOAN_DISBURSEMENT")
								.status("SUCCESS")
								.message("Giải ngân khoản vay LOAN-003 thành công vào ví khách hàng")
								.createdAt(LocalDateTime.now().minusMonths(5))
								.preBalance(new BigDecimal("9930000000"))
								.postBalance(new BigDecimal("9900000000"))
								.build(),
						Transaction.builder()
								.referenceId("LOAN-004")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-001")
								.amount(new BigDecimal("10000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("LOAN_DISBURSEMENT")
								.status("SUCCESS")
								.message("Giải ngân khoản vay LOAN-004 thành công vào ví khách hàng")
								.createdAt(LocalDateTime.now().minusMonths(6))
								.preBalance(new BigDecimal("9900000000"))
								.postBalance(new BigDecimal("9890000000"))
								.build(),
						Transaction.builder()
								.referenceId("LOAN-005")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-005")
								.amount(new BigDecimal("40000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("LOAN_DISBURSEMENT")
								.status("SUCCESS")
								.message("Giải ngân khoản vay LOAN-005 thành công vào ví khách hàng")
								.createdAt(LocalDateTime.now().minusYears(1).minusMonths(1))
								.preBalance(new BigDecimal("9890000000"))
								.postBalance(new BigDecimal("9850000000"))
								.build(),

						// Giao dịch 6-7: Khách hàng trả nợ gốc + lãi (Tách quỹ LOAN_FUND và REVENUE_ACCOUNT)
						Transaction.builder()
								.referenceId("LOAN-001")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-001")
								.amount(new BigDecimal("5300000"))
								.feeAmount(new BigDecimal("300000")) // Tiền lãi ghi nhận doanh thu
								.transactionType("LOAN_REPAYMENT")
								.status("SUCCESS")
								.message("Thanh toán kỳ 1 khoản vay LOAN-001: 5,000,000đ gốc + 300,000đ lãi")
								.createdAt(LocalDateTime.now().minusMonths(1))
								.preBalance(new BigDecimal("9850000000"))
								.postBalance(new BigDecimal("9855000000"))
								.build(),
						Transaction.builder()
								.referenceId("LOAN-004")
								.systemAccountId("LOAN_FUND")
								.customerWalletId("WAL-USER-001")
								.amount(new BigDecimal("10200000"))
								.feeAmount(new BigDecimal("200000")) // Tiền lãi ghi nhận doanh thu
								.transactionType("LOAN_REPAYMENT")
								.status("SUCCESS")
								.message("Tất toán toàn bộ hợp đồng LOAN-004: 10,000,000đ gốc + 200,000đ lãi")
								.createdAt(LocalDateTime.now().minusMonths(3))
								.preBalance(new BigDecimal("9855000000"))
								.postBalance(new BigDecimal("9865000000"))
								.build(),

						// Giao dịch 8-9: Nạp / Rút ví người dùng
						Transaction.builder()
								.referenceId("MB-TOPUP-090123")
								.systemAccountId(null)
								.customerWalletId("WAL-USER-001")
								.amount(new BigDecimal("10000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("WALLET_TOPUP")
								.status("SUCCESS")
								.message("Nạp tiền vào ví điện tử từ tài khoản ngân hàng liên kết MB Bank")
								.createdAt(LocalDateTime.now().minusDays(15))
								.build(),
						Transaction.builder()
								.referenceId("VCB-WD-001100")
								.systemAccountId(null)
								.customerWalletId("WAL-USER-002")
								.amount(new BigDecimal("2000000"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("WALLET_WITHDRAWAL")
								.status("SUCCESS")
								.message("Rút tiền từ ví điện tử về tài khoản ngân hàng liên kết Vietcombank")
								.createdAt(LocalDateTime.now().minusDays(5))
								.build(),

						// Giao dịch 10: Chi trả lương nhân sự tháng 8 từ quỹ PAYROLL_FUND
						Transaction.builder()
								.referenceId("PAYROLL-2026-08")
								.systemAccountId("PAYROLL_FUND")
								.customerWalletId(null)
								.amount(new BigDecimal("51487273"))
								.feeAmount(BigDecimal.ZERO)
								.transactionType("SALARY_DISBURSEMENT")
								.status("SUCCESS")
								.message("Chi trả lương nhân viên Tháng 08/2026 cho 3 nhân sự vận hành MyPay")
								.createdAt(LocalDateTime.of(2026, 8, 31, 15, 30))
								.preBalance(new BigDecimal("2000000000"))
								.postBalance(new BigDecimal("1948512727"))
								.build()
				));
				System.out.println(">>> Đã nạp thành công 10 giao dịch mẫu vào bảng transactions!");
			}
		};
	}
}
