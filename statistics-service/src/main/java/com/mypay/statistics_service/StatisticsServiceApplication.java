package com.mypay.statistics_service;

import com.mypay.statistics_service.entities.LoanStats;
import com.mypay.statistics_service.entities.PerformanceStats;
import com.mypay.statistics_service.entities.TransactionStats;
import com.mypay.statistics_service.entities.UserStats;
import com.mypay.statistics_service.repositories.LoanStatsRepository;
import com.mypay.statistics_service.repositories.PerformanceStatsRepository;
import com.mypay.statistics_service.repositories.TransactionStatsRepository;
import com.mypay.statistics_service.repositories.UserStatsRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class StatisticsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(StatisticsServiceApplication.class, args);
	}

	@Bean
	CommandLineRunner seedElasticsearchData(UserStatsRepository userStatsRepo,
	                                       LoanStatsRepository loanStatsRepo,
	                                       PerformanceStatsRepository perfStatsRepo,
	                                       TransactionStatsRepository txStatsRepo) {
		return args -> {
			try {
				// 1. Seed UserStats (Bao gồm người dùng mới 7 ngày gần nhất để vẽ biểu đồ tăng trưởng)
				if (userStatsRepo.count() == 0) {
					userStatsRepo.saveAll(List.of(
							UserStats.builder().id("CUS-USER-001").username("user").role("USER").registrationDate(LocalDateTime.now().minusMonths(6)).build(),
							UserStats.builder().id("CUS-USER-002").username("user2").role("USER").registrationDate(LocalDateTime.now().minusMonths(4)).build(),
							UserStats.builder().id("CUS-USER-003").username("user3").role("USER").registrationDate(LocalDateTime.now().minusMonths(3)).build(),
							UserStats.builder().id("CUS-USER-004").username("dungpham").role("USER").registrationDate(LocalDateTime.now().minusDays(3).withHour(9)).build(),
							UserStats.builder().id("CUS-USER-005").username("minhem").role("USER").registrationDate(LocalDateTime.now().minusDays(6).withHour(15)).build(),
							// 7 users đăng ký trong 7 ngày gần nhất
							UserStats.builder().id("CUS-USER-006").username("hoanglan").role("USER").registrationDate(LocalDateTime.now().minusDays(6).withHour(10)).build(),
							UserStats.builder().id("CUS-USER-007").username("thanhtung").role("USER").registrationDate(LocalDateTime.now().minusDays(5).withHour(11)).build(),
							UserStats.builder().id("CUS-USER-008").username("ngocmai").role("USER").registrationDate(LocalDateTime.now().minusDays(4).withHour(14)).build(),
							UserStats.builder().id("CUS-USER-009").username("quangkhai").role("USER").registrationDate(LocalDateTime.now().minusDays(3).withHour(16)).build(),
							UserStats.builder().id("CUS-USER-010").username("thuha").role("USER").registrationDate(LocalDateTime.now().minusDays(2).withHour(9)).build(),
							UserStats.builder().id("CUS-USER-011").username("ducphuc").role("USER").registrationDate(LocalDateTime.now().minusDays(1).withHour(15)).build(),
							UserStats.builder().id("CUS-USER-012").username("kimngan").role("USER").registrationDate(LocalDateTime.now().minusHours(3)).build(),
							// Nhân viên hệ thống
							UserStats.builder().id("EMP-001").username("admin").role("ADMIN").registrationDate(LocalDateTime.now().minusYears(1)).build(),
							UserStats.builder().id("EMP-APPRAISER-001").username("appraiser").role("APPRAISER").registrationDate(LocalDateTime.now().minusMonths(6)).build(),
							UserStats.builder().id("EMP-APPROVER-001").username("approver").role("APPROVER").registrationDate(LocalDateTime.now().minusYears(1)).build(),
							UserStats.builder().id("EMP-ACCOUNTANT-001").username("accountant").role("ACCOUNTANT").registrationDate(LocalDateTime.now().minusMonths(3)).build()
					));
					System.out.println(">>> [Elasticsearch] Đã nạp 16 UserStats thành công!");
				}

				// 2. Seed LoanStats (Đồng bộ 100% với PostgreSQL Loan & 5 Debt Groups)
				if (loanStatsRepo.count() == 0) {
					loanStatsRepo.saveAll(List.of(
							LoanStats.builder()
									.loanId("LOAN-001")
									.status("ACTIVE")
									.amount(20000000.0)
									.customerId("CUS-USER-001")
									.actorId("EMP-APPROVER-001")
									.debtGroup(1) // Nhóm 1: Đủ tiêu chuẩn (dư nợ 15M)
									.outstandingPrincipal(15000000.0)
									.lastModifiedDate(LocalDateTime.now().minusMonths(1))
									.build(),
							LoanStats.builder()
									.loanId("LOAN-002")
									.status("ACTIVE")
									.amount(50000000.0)
									.customerId("CUS-USER-002")
									.actorId("EMP-APPROVER-001")
									.debtGroup(2) // Nhóm 2: Cần chú ý (dư nợ 48M)
									.outstandingPrincipal(48000000.0)
									.lastModifiedDate(LocalDateTime.now().minusDays(10))
									.build(),
							LoanStats.builder()
									.loanId("LOAN-003")
									.status("ACTIVE")
									.amount(30000000.0)
									.customerId("CUS-USER-003")
									.actorId("EMP-APPROVER-001")
									.debtGroup(3) // Nhóm 3: Dưới tiêu chuẩn - Nợ xấu (dư nợ 30M)
									.outstandingPrincipal(30000000.0)
									.lastModifiedDate(LocalDateTime.now().minusDays(30))
									.build(),
							LoanStats.builder()
									.loanId("LOAN-004")
									.status("CLOSED")
									.amount(10000000.0)
									.customerId("CUS-USER-001")
									.actorId("EMP-APPROVER-001")
									.debtGroup(1) // Đã tất toán hoàn toàn
									.outstandingPrincipal(0.0)
									.lastModifiedDate(LocalDateTime.now().minusMonths(2))
									.build(),
							LoanStats.builder()
									.loanId("LOAN-005")
									.status("ACTIVE")
									.amount(40000000.0)
									.customerId("CUS-USER-005")
									.actorId("EMP-APPROVER-001")
									.debtGroup(5) // Nhóm 5: Có khả năng mất vốn - Nợ xấu (dư nợ 40M)
									.outstandingPrincipal(40000000.0)
									.lastModifiedDate(LocalDateTime.now().minusDays(60))
									.build()
					));
					System.out.println(">>> [Elasticsearch] Đã nạp 5 LoanStats (khớp PostgreSQL Debt Groups 1, 2, 3, 5) thành công!");
				}

				// 3. Seed PerformanceStats (KPI Tác vụ hoàn thành)
				if (perfStatsRepo.count() == 0) {
					perfStatsRepo.saveAll(List.of(
							PerformanceStats.builder().id("PERF-01").employeeId("EMP-APPRAISER-001").role("APPRAISER").actionType("APPRAISED_LOAN").referenceId("APP-001").actionDate(LocalDateTime.now().minusMonths(2)).build(),
							PerformanceStats.builder().id("PERF-02").employeeId("EMP-APPRAISER-001").role("APPRAISER").actionType("APPRAISED_LOAN").referenceId("APP-002").actionDate(LocalDateTime.now().minusMonths(3)).build(),
							PerformanceStats.builder().id("PERF-03").employeeId("EMP-APPRAISER-001").role("APPRAISER").actionType("APPRAISED_LOAN").referenceId("APP-003").actionDate(LocalDateTime.now().minusMonths(5)).build(),
							PerformanceStats.builder().id("PERF-04").employeeId("EMP-APPRAISER-001").role("APPRAISER").actionType("APPRAISED_LOAN").referenceId("APP-004").actionDate(LocalDateTime.now().minusMonths(6)).build(),
							PerformanceStats.builder().id("PERF-05").employeeId("EMP-APPROVER-001").role("APPROVER").actionType("APPROVED_LOAN").referenceId("LOAN-001").actionDate(LocalDateTime.now().minusMonths(2)).build(),
							PerformanceStats.builder().id("PERF-06").employeeId("EMP-APPROVER-001").role("APPROVER").actionType("APPROVED_LOAN").referenceId("LOAN-002").actionDate(LocalDateTime.now().minusMonths(3)).build(),
							PerformanceStats.builder().id("PERF-07").employeeId("EMP-APPROVER-001").role("APPROVER").actionType("APPROVED_LOAN").referenceId("LOAN-003").actionDate(LocalDateTime.now().minusMonths(5)).build(),
							PerformanceStats.builder().id("PERF-08").employeeId("EMP-APPROVER-001").role("APPROVER").actionType("APPROVED_LOAN").referenceId("LOAN-004").actionDate(LocalDateTime.now().minusMonths(6)).build(),
							PerformanceStats.builder().id("PERF-09").employeeId("EMP-ACCOUNTANT-001").role("ACCOUNTANT").actionType("DISBURSED_LOAN").referenceId("LOAN-001").actionDate(LocalDateTime.now().minusMonths(2)).build(),
							PerformanceStats.builder().id("PERF-10").employeeId("EMP-ACCOUNTANT-001").role("ACCOUNTANT").actionType("DISBURSED_LOAN").referenceId("LOAN-002").actionDate(LocalDateTime.now().minusMonths(3)).build(),
							PerformanceStats.builder().id("PERF-11").employeeId("EMP-ACCOUNTANT-001").role("ACCOUNTANT").actionType("DISBURSED_LOAN").referenceId("LOAN-003").actionDate(LocalDateTime.now().minusMonths(5)).build()
					));
					System.out.println(">>> [Elasticsearch] Đã nạp PerformanceStats nhân viên thành công!");
				}

				// 4. Seed TransactionStats (Khớp 100% với 10 transactions trong PostgreSQL)
				if (txStatsRepo.count() == 0) {
					txStatsRepo.saveAll(List.of(
							TransactionStats.builder().transactionId("TX-SEED-001").referenceId("LOAN-001").transactionType("LOAN_DISBURSEMENT").amount(new BigDecimal("20000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 8, 15, 9, 0, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-002").referenceId("LOAN-002").transactionType("LOAN_DISBURSEMENT").amount(new BigDecimal("50000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 8, 20, 10, 15, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-003").referenceId("LOAN-003").transactionType("LOAN_DISBURSEMENT").amount(new BigDecimal("30000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 7, 20, 14, 0, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-004").referenceId("LOAN-004").transactionType("LOAN_DISBURSEMENT").amount(new BigDecimal("10000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 6, 1, 11, 30, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-005").referenceId("LOAN-005").transactionType("LOAN_DISBURSEMENT").amount(new BigDecimal("40000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 2, 1, 8, 45, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-006").referenceId("LOAN-001-K1").transactionType("LOAN_REPAYMENT").amount(new BigDecimal("5300000")).feeAmount(new BigDecimal("300000")).status("SUCCESS").createdAt(LocalDateTime.of(2026, 9, 1, 14, 30, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-007").referenceId("LOAN-004-ALL").transactionType("LOAN_REPAYMENT").amount(new BigDecimal("10200000")).feeAmount(new BigDecimal("200000")).status("SUCCESS").createdAt(LocalDateTime.of(2026, 8, 1, 16, 0, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-008").referenceId("WALLET-001").transactionType("WALLET_TOPUP").amount(new BigDecimal("10000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 8, 10, 8, 0, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-009").referenceId("WALLET-001").transactionType("WALLET_WITHDRAW").amount(new BigDecimal("2000000")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 8, 12, 11, 0, 0)).build(),
							TransactionStats.builder().transactionId("TX-SEED-010").referenceId("PAYROLL-202608-001").transactionType("PAYROLL_DISBURSEMENT").amount(new BigDecimal("51487273")).feeAmount(BigDecimal.ZERO).status("SUCCESS").createdAt(LocalDateTime.of(2026, 9, 5, 16, 45, 0)).build()
					));
					System.out.println(">>> [Elasticsearch] Đã nạp 10 TransactionStats thành công!");
				}
			} catch (Exception ex) {
				System.err.println(">>> [Elasticsearch] Lỗi khi nạp dữ liệu thống kê mẫu: " + ex.getMessage());
			}
		};
	}
}
