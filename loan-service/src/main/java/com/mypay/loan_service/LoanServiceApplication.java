package com.mypay.loan_service;

import com.mypay.loan_service.entities.InterestRateConfig;
import com.mypay.loan_service.entities.Loan;
import com.mypay.loan_service.entities.LoanApplication;
import com.mypay.loan_service.entities.RepaymentSchedule;
import com.mypay.loan_service.repositories.InterestRateConfigRepository;
import com.mypay.loan_service.repositories.LoanApplicationRepository;
import com.mypay.loan_service.repositories.LoanRepository;
import com.mypay.loan_service.repositories.RepaymentScheduleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@EnableFeignClients
@EnableScheduling
@EnableCaching
@SpringBootApplication
public class LoanServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(LoanServiceApplication.class, args);
	}

	@Bean
	public CommandLineRunner initData(InterestRateConfigRepository rateRepository,
	                                  LoanRepository loanRepo,
	                                  jakarta.persistence.EntityManager em,
	                                  org.springframework.transaction.PlatformTransactionManager transactionManager) {
		org.springframework.transaction.support.TransactionTemplate transactionTemplate = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
		return args -> {
			// 1. Cấu hình bảng lãi suất
			if (rateRepository.count() == 0) {
				List<InterestRateConfig> configs = List.of(
						InterestRateConfig.builder().tierName("Dưới 100TR").minAmount(BigDecimal.ZERO).maxAmount(new BigDecimal("99999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("28.0")).build(),
						InterestRateConfig.builder().tierName("100 - 199TR").minAmount(new BigDecimal("100000000")).maxAmount(new BigDecimal("199999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("24.0")).build(),
						InterestRateConfig.builder().tierName("200 - 299TR").minAmount(new BigDecimal("200000000")).maxAmount(new BigDecimal("299999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("20.0")).build(),
						InterestRateConfig.builder().tierName("300 - 399TR").minAmount(new BigDecimal("300000000")).maxAmount(new BigDecimal("399999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("18.0")).build(),
						InterestRateConfig.builder().tierName("400 - 499TR").minAmount(new BigDecimal("400000000")).maxAmount(new BigDecimal("499999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("16.0")).build(),
						InterestRateConfig.builder().tierName("500 - 699TR").minAmount(new BigDecimal("500000000")).maxAmount(new BigDecimal("699999999")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("14.5")).build(),
						InterestRateConfig.builder().tierName("700 - 1 TỶ 2").minAmount(new BigDecimal("700000000")).maxAmount(new BigDecimal("1200000000")).minTermMonths(1).maxTermMonths(60).interestRate(new BigDecimal("13.0")).build()
				);
				rateRepository.saveAll(configs);
				System.out.println("=== ĐÃ KHỞI TẠO THÀNH CÔNG BẢNG LÃI SUẤT MẪU (SHINHAN BANK) ===");
			}

			// 2. Dữ liệu mẫu các khoản vay và lịch trả nợ bằng Native SQL (Bypass Hibernate merge)
			transactionTemplate.execute(status -> {
				Long count = ((Number) em.createNativeQuery("SELECT count(*) FROM loans").getSingleResult()).longValue();
				if (count == 0) {
					// Khoản vay 1: LOAN-001 (Khách 1, DebtGroup 1 - Đủ tiêu chuẩn, 20M, Dư nợ 15M, Đang hoạt động)
					insertApplication(em, "APP-001", "CUS-USER-001", new BigDecimal("20000000"), 12,
							"Vay tiêu dùng mua sắm thiết bị gia đình", "DISBURSED", new BigDecimal("18000000"),
							"Nhân viên văn phòng", "Nguyễn Văn B", "0912999888", LocalDateTime.now().minusMonths(2));

					insertLoan(em, "LOAN-001", "APP-001", "CUS-USER-001", new BigDecimal("20000000"), new BigDecimal("18.0"),
							new BigDecimal("15000000"), 1, "ACTIVE", LocalDateTime.now().minusMonths(2),
							"EMP-ACCOUNTANT-001", "Nguyễn Kế Toán", LocalDateTime.now().minusMonths(2), LocalDateTime.now().minusMonths(1));

					insertSchedule(em, "LOAN-001", 1, LocalDate.now().minusMonths(1), new BigDecimal("5000000"),
							new BigDecimal("300000"), BigDecimal.ZERO, "PAID", LocalDateTime.now().minusMonths(1));
					insertSchedule(em, "LOAN-001", 2, LocalDate.now().plusDays(15), new BigDecimal("5000000"),
							new BigDecimal("225000"), BigDecimal.ZERO, "UNPAID", null);

					// Khoản vay 2: LOAN-002 (Khách 2, DebtGroup 2 - Nợ cần chú ý quá hạn 20 ngày, 50M, Dư nợ 48M)
					insertApplication(em, "APP-002", "CUS-USER-002", new BigDecimal("50000000"), 24,
							"Vay bổ sung vốn kinh doanh nhà hàng", "DISBURSED", new BigDecimal("35000000"),
							"Chủ hộ kinh doanh", "Trần Văn C", "0988111222", LocalDateTime.now().minusMonths(3));

					insertLoan(em, "LOAN-002", "APP-002", "CUS-USER-002", new BigDecimal("50000000"), new BigDecimal("16.0"),
							new BigDecimal("48000000"), 2, "ACTIVE", LocalDateTime.now().minusMonths(3),
							"EMP-ACCOUNTANT-001", "Nguyễn Kế Toán", LocalDateTime.now().minusMonths(3), LocalDateTime.now().minusDays(10));

					insertSchedule(em, "LOAN-002", 1, LocalDate.now().minusDays(20), new BigDecimal("2000000"),
							new BigDecimal("640000"), new BigDecimal("150000"), "OVERDUE", null);

					// Khoản vay 3: LOAN-003 (Khách 3, DebtGroup 3 - Nợ dưới tiêu chuẩn quá hạn >90 ngày, 30M, Dư nợ 30M)
					insertApplication(em, "APP-003", "CUS-USER-003", new BigDecimal("30000000"), 12,
							"Vay sửa chữa cải tạo nhà ở", "DISBURSED", new BigDecimal("15000000"),
							"Kỹ sư xây dựng", "Lê Văn D", "0933444555", LocalDateTime.now().minusMonths(5));

					insertLoan(em, "LOAN-003", "APP-003", "CUS-USER-003", new BigDecimal("30000000"), new BigDecimal("20.0"),
							new BigDecimal("30000000"), 3, "ACTIVE", LocalDateTime.now().minusMonths(5),
							"EMP-ACCOUNTANT-001", "Nguyễn Kế Toán", LocalDateTime.now().minusMonths(5), LocalDateTime.now().minusDays(30));

					insertSchedule(em, "LOAN-003", 1, LocalDate.now().minusDays(100), new BigDecimal("2500000"),
							new BigDecimal("500000"), new BigDecimal("250000"), "OVERDUE", null);
					insertSchedule(em, "LOAN-003", 2, LocalDate.now().minusDays(70), new BigDecimal("2500000"),
							new BigDecimal("460000"), new BigDecimal("250000"), "OVERDUE", null);

					// Khoản vay 4: LOAN-004 (Khách 1, Đã tất toán hoàn toàn - CLOSED)
					insertApplication(em, "APP-004", "CUS-USER-001", new BigDecimal("10000000"), 6,
							"Vay ngắn hạn đóng học phí", "CLOSED", new BigDecimal("18000000"),
							"Nhân viên văn phòng", null, null, LocalDateTime.now().minusMonths(6));

					insertLoan(em, "LOAN-004", "APP-004", "CUS-USER-001", new BigDecimal("10000000"), new BigDecimal("22.0"),
							BigDecimal.ZERO, 1, "CLOSED", LocalDateTime.now().minusMonths(6),
							"EMP-ACCOUNTANT-001", "Nguyễn Kế Toán", LocalDateTime.now().minusMonths(6), LocalDateTime.now().minusMonths(2));

					insertSchedule(em, "LOAN-004", 1, LocalDate.now().minusMonths(3), new BigDecimal("10000000"),
							new BigDecimal("200000"), BigDecimal.ZERO, "PAID", LocalDateTime.now().minusMonths(3));

					// Khoản vay 5: LOAN-005 (Khách 5 CUS-USER-005, Nợ nhóm 5 MẤT VỐN > 360 ngày, Account BỊ KHÓA)
					insertApplication(em, "APP-005", "CUS-USER-005", new BigDecimal("40000000"), 12,
							"Vay tiêu dùng mở rộng kinh doanh online", "DISBURSED", new BigDecimal("20000000"),
							"Kinh doanh tự do", "Đỗ Văn E", "0988777666", LocalDateTime.now().minusYears(1).minusMonths(1));

					insertLoan(em, "LOAN-005", "APP-005", "CUS-USER-005", new BigDecimal("40000000"), new BigDecimal("24.0"),
							new BigDecimal("40000000"), 5, "ACTIVE", LocalDateTime.now().minusYears(1).minusMonths(1),
							"EMP-ACCOUNTANT-001", "Nguyễn Kế Toán", LocalDateTime.now().minusYears(1).minusMonths(1), LocalDateTime.now().minusDays(90));

					insertSchedule(em, "LOAN-005", 1, LocalDate.now().minusDays(370), new BigDecimal("3500000"),
							new BigDecimal("800000"), new BigDecimal("500000"), "OVERDUE", null);
					insertSchedule(em, "LOAN-005", 2, LocalDate.now().minusDays(340), new BigDecimal("3500000"),
							new BigDecimal("800000"), new BigDecimal("500000"), "OVERDUE", null);

					System.out.println("=== ĐÃ KHỞI TẠO THÀNH CÔNG 5 KHOẢN VAY MẪU VỚI NHÓM NỢ 1, 2, 3, 5 VÀ CÁC TRẠNG THÁI ACTIVE/CLOSED/OVERDUE ===");
				}
				return null;
			});
		};
	}

	private void insertApplication(jakarta.persistence.EntityManager em, String id, String accountId, BigDecimal amount, int termMonths,
	                               String purpose, String status, BigDecimal income, String occupation,
	                               String refName, String refPhone, LocalDateTime createdAt) {
		em.createNativeQuery("INSERT INTO loan_applications (id, account_id, requested_amount, term_months, purpose, status, monthly_income, occupation, reference_name, reference_phone, created_at, updated_at) " +
						"VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
				.setParameter(1, id)
				.setParameter(2, accountId)
				.setParameter(3, amount)
				.setParameter(4, termMonths)
				.setParameter(5, purpose)
				.setParameter(6, status)
				.setParameter(7, income)
				.setParameter(8, occupation)
				.setParameter(9, refName)
				.setParameter(10, refPhone)
				.setParameter(11, createdAt != null ? createdAt : LocalDateTime.now())
				.setParameter(12, LocalDateTime.now())
				.executeUpdate();
	}

	private void insertLoan(jakarta.persistence.EntityManager em, String id, String appId, String accountId, BigDecimal principal,
	                        BigDecimal rate, BigDecimal outstanding, int debtGroup, String status,
	                        LocalDateTime disbursedAt, String disbursedBy, String disburserName,
	                        LocalDateTime createdAt, LocalDateTime updatedAt) {
		em.createNativeQuery("INSERT INTO loans (id, application_id, account_id, principal_amount, interest_rate, outstanding_principal, debt_group, status, disbursed_at, disbursed_by, disburser_name, created_at, updated_at) " +
						"VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
				.setParameter(1, id)
				.setParameter(2, appId)
				.setParameter(3, accountId)
				.setParameter(4, principal)
				.setParameter(5, rate)
				.setParameter(6, outstanding)
				.setParameter(7, debtGroup)
				.setParameter(8, status)
				.setParameter(9, disbursedAt)
				.setParameter(10, disbursedBy)
				.setParameter(11, disburserName)
				.setParameter(12, createdAt != null ? createdAt : LocalDateTime.now())
				.setParameter(13, updatedAt != null ? updatedAt : LocalDateTime.now())
				.executeUpdate();
	}

	private void insertSchedule(jakarta.persistence.EntityManager em, String loanId, int installmentNumber, LocalDate dueDate,
	                            BigDecimal principalDue, BigDecimal interestDue, BigDecimal penaltyFee, String status, LocalDateTime paidAt) {
		em.createNativeQuery("INSERT INTO repayment_schedules (id, loan_id, installment_number, due_date, principal_due, interest_due, penalty_fee, status, paid_at) " +
						"VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")
				.setParameter(1, java.util.UUID.randomUUID().toString())
				.setParameter(2, loanId)
				.setParameter(3, installmentNumber)
				.setParameter(4, dueDate)
				.setParameter(5, principalDue)
				.setParameter(6, interestDue)
				.setParameter(7, penaltyFee != null ? penaltyFee : BigDecimal.ZERO)
				.setParameter(8, status)
				.setParameter(9, paidAt)
				.executeUpdate();
	}

}
