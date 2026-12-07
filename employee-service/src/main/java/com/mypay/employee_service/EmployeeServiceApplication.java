package com.mypay.employee_service;

import com.mypay.employee_service.entities.AttendanceRecord;
import com.mypay.employee_service.entities.EmployeeProfile;
import com.mypay.employee_service.entities.Payroll;
import com.mypay.employee_service.entities.SalaryContract;
import com.mypay.employee_service.entities.SalaryPaymentHistory;
import com.mypay.employee_service.repositories.AttendanceRecordRepository;
import com.mypay.employee_service.repositories.EmployeeProfileRepository;
import com.mypay.employee_service.repositories.PayrollRepository;
import com.mypay.employee_service.repositories.SalaryContractRepository;
import com.mypay.employee_service.repositories.SalaryPaymentHistoryRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class EmployeeServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(EmployeeServiceApplication.class, args);
	}

	@Bean
	ApplicationRunner dataSeeding(EmployeeProfileRepository empRepo,
	                              SalaryContractRepository contractRepo,
	                              AttendanceRecordRepository attendanceRepo,
	                              PayrollRepository payrollRepo,
	                              SalaryPaymentHistoryRepository paymentRepo) {
		return args -> {
			if (empRepo.count() == 0) {
				// 1. Hồ sơ 4 nhân sự
				EmployeeProfile admin = empRepo.save(EmployeeProfile.builder()
						.id("EMP-ADMIN-001")
						.fullName("Trần Giám Đốc")
						.role("ADMIN")
						.email("admin@mypay.com")
						.status("Active")
						.baseSalary(new BigDecimal("50000000"))
						.department("Phòng Điều Hành")
						.joinDate(LocalDate.now().minusMonths(6))
						.bankName("Vietcombank")
						.bankAccountNumber("001100123456")
						.bankAccountName("TRAN GIAM DOC")
						.build());

				EmployeeProfile appraiser = empRepo.save(EmployeeProfile.builder()
						.id("EMP-APPRAISER-001")
						.fullName("Lê Thẩm Định")
						.role("APPRAISER")
						.email("appraiser@mypay.com")
						.status("Active")
						.baseSalary(new BigDecimal("15000000"))
						.department("Phòng Thẩm Định")
						.joinDate(LocalDate.now().minusMonths(6))
						.bankName("MB Bank")
						.bankAccountNumber("038899988899")
						.bankAccountName("LE THAM DINH")
						.build());

				EmployeeProfile approver = empRepo.save(EmployeeProfile.builder()
						.id("EMP-APPROVER-001")
						.fullName("Phạm Phê Duyệt")
						.role("APPROVER")
						.email("approver@mypay.com")
						.status("Active")
						.baseSalary(new BigDecimal("25000000"))
						.department("Phòng Tín Dụng")
						.joinDate(LocalDate.now().minusYears(1))
						.bankName("Techcombank")
						.bankAccountNumber("190355112233")
						.bankAccountName("PHAM PHE DUYET")
						.build());

				EmployeeProfile accountant = empRepo.save(EmployeeProfile.builder()
						.id("EMP-ACCOUNTANT-001")
						.fullName("Nguyễn Kế Toán")
						.role("ACCOUNTANT")
						.email("accountant@mypay.com")
						.status("Active")
						.baseSalary(new BigDecimal("18000000"))
						.department("Phòng Kế Toán")
						.joinDate(LocalDate.now().minusMonths(3))
						.bankName("BIDV")
						.bankAccountNumber("120100088877")
						.bankAccountName("NGUYEN KE TOAN")
						.build());

				// 2. Hợp đồng lương cho 3 nhân sự vận hành (Loại trừ Admin)
				BigDecimal lunchAllowance = new BigDecimal("730000");
				contractRepo.save(SalaryContract.builder()
						.employeeProfile(appraiser)
						.baseSalary(appraiser.getBaseSalary())
						.positionAllowance(BigDecimal.ZERO)
						.lunchAllowance(lunchAllowance)
						.kpiRatePerTask(new BigDecimal("50000"))
						.insuranceContributionRate(new BigDecimal("0.105"))
						.standardWorkDays(22)
						.contractType("FULL_TIME")
						.effectiveFrom(appraiser.getJoinDate())
						.status("ACTIVE")
						.build());

				contractRepo.save(SalaryContract.builder()
						.employeeProfile(approver)
						.baseSalary(approver.getBaseSalary())
						.positionAllowance(BigDecimal.ZERO)
						.lunchAllowance(lunchAllowance)
						.kpiRatePerTask(new BigDecimal("30000"))
						.insuranceContributionRate(new BigDecimal("0.105"))
						.standardWorkDays(22)
						.contractType("FULL_TIME")
						.effectiveFrom(approver.getJoinDate())
						.status("ACTIVE")
						.build());

				contractRepo.save(SalaryContract.builder()
						.employeeProfile(accountant)
						.baseSalary(accountant.getBaseSalary())
						.positionAllowance(BigDecimal.ZERO)
						.lunchAllowance(lunchAllowance)
						.kpiRatePerTask(new BigDecimal("40000"))
						.insuranceContributionRate(new BigDecimal("0.105"))
						.standardWorkDays(22)
						.contractType("FULL_TIME")
						.effectiveFrom(accountant.getJoinDate())
						.status("ACTIVE")
						.build());

				// 3. Chấm công 20 ngày làm việc tháng 08/2026 cho 3 nhân sự
				List<AttendanceRecord> attendanceList = new ArrayList<>();
				List<EmployeeProfile> staffList = List.of(appraiser, approver, accountant);
				for (int day = 3; day <= 28; day++) {
					LocalDate workDate = LocalDate.of(2026, 8, day);
					if (workDate.getDayOfWeek().getValue() >= 6) continue; // Bỏ qua Thứ 7, CN
					for (EmployeeProfile staff : staffList) {
						attendanceList.add(AttendanceRecord.builder()
								.employeeProfile(staff)
								.attendanceDate(workDate)
								.checkInTime(workDate.atTime(8, 0, 0))
								.checkOutTime(workDate.atTime(17, 30, 0))
								.workHours(8.0)
								.lateMinutes(0)
								.earlyLeaveMinutes(0)
								.attendanceType("WORK")
								.status("ON_TIME")
								.build());
					}
				}
				attendanceRepo.saveAll(attendanceList);

				// 4. Bảng lương Tháng 08/2026 (ĐÃ THANH TOÁN - PAID)
				Payroll p1 = payrollRepo.save(Payroll.builder()
						.employeeProfile(appraiser)
						.month(8).year(2026)
						.standardWorkDays(22).actualWorkDays(20.0)
						.baseSalary(new BigDecimal("15000000"))
						.actualBaseSalary(new BigDecimal("13636364"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(30L)
						.kpiRate(new BigDecimal("50000"))
						.kpiBonusAmount(new BigDecimal("1500000"))
						.grossSalary(new BigDecimal("15866364"))
						.insuranceDeduction(new BigDecimal("1575000"))
						.personalIncomeTax(BigDecimal.ZERO)
						.deductionAmount(new BigDecimal("1575000"))
						.netSalary(new BigDecimal("14291364"))
						.paymentStatus("PAID")
						.kpiDetails("Thẩm định thành công 30 hồ sơ tín dụng x 50,000 VNĐ/hồ sơ")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.of(2026, 8, 31, 10, 0))
						.paidAt(LocalDateTime.of(2026, 8, 31, 15, 30))
						.createdAt(LocalDateTime.of(2026, 8, 31, 9, 0))
						.build());

				paymentRepo.save(SalaryPaymentHistory.builder()
						.payroll(p1)
						.accountantId("EMP-ACCOUNTANT-001")
						.paidAmount(p1.getNetSalary())
						.paymentDate(LocalDateTime.of(2026, 8, 31, 15, 30))
						.paymentMethod("BANK_TRANSFER")
						.transactionReference("UNC-202608-001")
						.companyBankSource("MB-MYPAY-OPERATING-01")
						.recipientBankName(appraiser.getBankName())
						.recipientAccountNumber(appraiser.getBankAccountNumber())
						.recipientAccountName(appraiser.getBankAccountName())
						.build());

				Payroll p2 = payrollRepo.save(Payroll.builder()
						.employeeProfile(approver)
						.month(8).year(2026)
						.standardWorkDays(22).actualWorkDays(20.0)
						.baseSalary(new BigDecimal("25000000"))
						.actualBaseSalary(new BigDecimal("22727273"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(40L)
						.kpiRate(new BigDecimal("30000"))
						.kpiBonusAmount(new BigDecimal("1200000"))
						.grossSalary(new BigDecimal("24657273"))
						.insuranceDeduction(new BigDecimal("2625000"))
						.personalIncomeTax(new BigDecimal("830000"))
						.deductionAmount(new BigDecimal("3455000"))
						.netSalary(new BigDecimal("21202273"))
						.paymentStatus("PAID")
						.kpiDetails("Phê duyệt 40 lượt hồ sơ vay đúng SLA x 30,000 VNĐ/lượt")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.of(2026, 8, 31, 10, 0))
						.paidAt(LocalDateTime.of(2026, 8, 31, 15, 30))
						.createdAt(LocalDateTime.of(2026, 8, 31, 9, 0))
						.build());

				paymentRepo.save(SalaryPaymentHistory.builder()
						.payroll(p2)
						.accountantId("EMP-ACCOUNTANT-001")
						.paidAmount(p2.getNetSalary())
						.paymentDate(LocalDateTime.of(2026, 8, 31, 15, 30))
						.paymentMethod("BANK_TRANSFER")
						.transactionReference("UNC-202608-002")
						.companyBankSource("MB-MYPAY-OPERATING-01")
						.recipientBankName(approver.getBankName())
						.recipientAccountNumber(approver.getBankAccountNumber())
						.recipientAccountName(approver.getBankAccountName())
						.build());

				Payroll p3 = payrollRepo.save(Payroll.builder()
						.employeeProfile(accountant)
						.month(8).year(2026)
						.standardWorkDays(22).actualWorkDays(20.0)
						.baseSalary(new BigDecimal("18000000"))
						.actualBaseSalary(new BigDecimal("16363636"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(25L)
						.kpiRate(new BigDecimal("40000"))
						.kpiBonusAmount(new BigDecimal("1000000"))
						.grossSalary(new BigDecimal("18093636"))
						.insuranceDeduction(new BigDecimal("1890000"))
						.personalIncomeTax(new BigDecimal("210000"))
						.deductionAmount(new BigDecimal("2100000"))
						.netSalary(new BigDecimal("15993636"))
						.paymentStatus("PAID")
						.kpiDetails("Thực hiện 25 lệnh giải ngân và đối soát sổ cái x 40,000 VNĐ/lệnh")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.of(2026, 8, 31, 10, 0))
						.paidAt(LocalDateTime.of(2026, 8, 31, 15, 30))
						.createdAt(LocalDateTime.of(2026, 8, 31, 9, 0))
						.build());

				paymentRepo.save(SalaryPaymentHistory.builder()
						.payroll(p3)
						.accountantId("EMP-ACCOUNTANT-001")
						.paidAmount(p3.getNetSalary())
						.paymentDate(LocalDateTime.of(2026, 8, 31, 15, 30))
						.paymentMethod("BANK_TRANSFER")
						.transactionReference("UNC-202608-003")
						.companyBankSource("MB-MYPAY-OPERATING-01")
						.recipientBankName(accountant.getBankName())
						.recipientAccountNumber(accountant.getBankAccountNumber())
						.recipientAccountName(accountant.getBankAccountName())
						.build());

				// 5. Bảng lương Tháng 09/2026 (APPROVED - Chờ Kế Toán Giải Ngân)
				payrollRepo.save(Payroll.builder()
						.employeeProfile(appraiser)
						.month(9).year(2026)
						.standardWorkDays(22).actualWorkDays(22.0)
						.baseSalary(new BigDecimal("15000000"))
						.actualBaseSalary(new BigDecimal("15000000"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(35L)
						.kpiRate(new BigDecimal("50000"))
						.kpiBonusAmount(new BigDecimal("1750000"))
						.grossSalary(new BigDecimal("17480000"))
						.insuranceDeduction(new BigDecimal("1575000"))
						.personalIncomeTax(new BigDecimal("150000"))
						.deductionAmount(new BigDecimal("1725000"))
						.netSalary(new BigDecimal("15755000"))
						.paymentStatus("APPROVED")
						.kpiDetails("Thẩm định thành công 35 hồ sơ tín dụng x 50,000 VNĐ/hồ sơ")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.now().minusHours(2))
						.createdAt(LocalDateTime.now().minusDays(1))
						.build());

				payrollRepo.save(Payroll.builder()
						.employeeProfile(approver)
						.month(9).year(2026)
						.standardWorkDays(22).actualWorkDays(22.0)
						.baseSalary(new BigDecimal("25000000"))
						.actualBaseSalary(new BigDecimal("25000000"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(45L)
						.kpiRate(new BigDecimal("30000"))
						.kpiBonusAmount(new BigDecimal("1350000"))
						.grossSalary(new BigDecimal("27080000"))
						.insuranceDeduction(new BigDecimal("2625000"))
						.personalIncomeTax(new BigDecimal("1050000"))
						.deductionAmount(new BigDecimal("3675000"))
						.netSalary(new BigDecimal("23405000"))
						.paymentStatus("APPROVED")
						.kpiDetails("Phê duyệt 45 lượt hồ sơ vay đúng SLA x 30,000 VNĐ/lượt")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.now().minusHours(2))
						.createdAt(LocalDateTime.now().minusDays(1))
						.build());

				payrollRepo.save(Payroll.builder()
						.employeeProfile(accountant)
						.month(9).year(2026)
						.standardWorkDays(22).actualWorkDays(22.0)
						.baseSalary(new BigDecimal("18000000"))
						.actualBaseSalary(new BigDecimal("18000000"))
						.allowanceAmount(lunchAllowance)
						.kpiTasksCount(28L)
						.kpiRate(new BigDecimal("40000"))
						.kpiBonusAmount(new BigDecimal("1120000"))
						.grossSalary(new BigDecimal("19850000"))
						.insuranceDeduction(new BigDecimal("1890000"))
						.personalIncomeTax(new BigDecimal("340000"))
						.deductionAmount(new BigDecimal("2230000"))
						.netSalary(new BigDecimal("17620000"))
						.paymentStatus("APPROVED")
						.kpiDetails("Thực hiện 28 lệnh giải ngân và đối soát sổ cái x 40,000 VNĐ/lệnh")
						.approvedBy("EMP-ADMIN-001")
						.approvedAt(LocalDateTime.now().minusHours(2))
						.createdAt(LocalDateTime.now().minusDays(1))
						.build());

				System.out.println(">>> Đã nạp thành công bộ dữ liệu Nhân sự, Chấm công và Bảng lương MyPay chuẩn mẫu!");
			}
		};
	}

	@Bean
	ApplicationRunner systemSettingsSeeding(
			com.mypay.employee_service.repositories.SystemSettingRepository settingRepo,
			com.mypay.employee_service.repositories.AdminAuditLogRepository auditRepo) {
		return args -> {
			if (settingRepo.count() == 0) {
				List<com.mypay.employee_service.entities.SystemSetting> defaultSettings = List.of(
						// 1. NHÓM VÍ & GIAO DỊCH
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("WALLET_DEFAULT_LIMIT")
								.settingValue("50000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.WALLET)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức số dư ví mặc định")
								.description("Số dư tối đa được lưu trữ trong Ví điện tử MyPay của khách hàng cá nhân.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("WALLET_DAILY_MAX_DEPOSIT")
								.settingValue("100000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.WALLET)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức nạp ví tối đa trong ngày")
								.description("Tổng số tiền nạp vào ví từ tài khoản ngân hàng liên kết trong 24 giờ.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("WALLET_DAILY_MAX_WITHDRAW")
								.settingValue("50000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.WALLET)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức rút tiền tối đa trong ngày")
								.description("Tổng số tiền rút từ ví về tài khoản ngân hàng thụ hưởng trong 24 giờ.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("WALLET_MAX_SINGLE_TX")
								.settingValue("20000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.WALLET)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức tối đa cho 1 giao dịch đơn lẻ")
								.description("Ngưỡng chặn gian lận cho mỗi lệnh chuyển tiền hoặc thanh toán đơn lẻ.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),

						// 2. NHÓM TÍN DỤNG & ĐIỂM VAY
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("LOAN_CREDIT_SCORE_MIN")
								.settingValue("450")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.LOAN)
								.valueType(com.mypay.employee_service.entities.SettingValueType.NUMBER)
								.displayName("Điểm tín dụng tối thiểu được vay")
								.description("Ngưỡng điểm CIC / DTI tối thiểu để hồ sơ vay được chuyên viên thẩm định tiếp nhận.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("LOAN_MAX_TIER_1")
								.settingValue("100000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.LOAN)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức vay Hạng 1 (Điểm >= 750)")
								.description("Hạn mức tín dụng phê duyệt tối đa cho khách hàng uy tín cao (Hạng Bạch Kim).")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("LOAN_MAX_TIER_2")
								.settingValue("50000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.LOAN)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức vay Hạng 2 (Điểm 600 - 749)")
								.description("Hạn mức tín dụng phê duyệt tối đa cho khách hàng tiêu chuẩn (Hạng Vàng).")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("LOAN_MAX_TIER_3")
								.settingValue("20000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.LOAN)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Hạn mức vay Hạng 3 (Điểm 450 - 599)")
								.description("Hạn mức tín dụng phê duyệt tối đa cho khách hàng mới hoặc rủi ro trung bình.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),

						// 3. NHÓM BIỂU PHÍ & PHẠT CHẬM TRẢ
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("FEE_APPRAISAL_PERCENT")
								.settingValue("1.5")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.FEE_PENALTY)
								.valueType(com.mypay.employee_service.entities.SettingValueType.PERCENT)
								.displayName("Tỷ lệ phí thẩm định hồ sơ (%)")
								.description("Phí thẩm định giá trị tài sản và rủi ro tín dụng khấu trừ khi giải ngân.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("FEE_MANAGEMENT_PERCENT")
								.settingValue("0.5")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.FEE_PENALTY)
								.valueType(com.mypay.employee_service.entities.SettingValueType.PERCENT)
								.displayName("Tỷ lệ phí quản lý tài khoản vay (%)")
								.description("Phí quản lý nền tảng tính trên dư nợ gốc hàng kỳ.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("PENALTY_OVERDUE_DAILY_RATE")
								.settingValue("0.05")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.FEE_PENALTY)
								.valueType(com.mypay.employee_service.entities.SettingValueType.PERCENT)
								.displayName("Tỷ lệ phạt quá hạn (% / ngày)")
								.description("Lãi phạt tính trên dư nợ gốc quá hạn mỗi ngày theo trần quy định của Ngân hàng Nhà nước.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),

						// 4. NHÓM QUỸ & CẢNH BÁO AN TOÀN
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("FUND_LOAN_MIN_ALERT")
								.settingValue("1000000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.FUND_ALERT)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Ngưỡng cảnh báo an toàn Quỹ cho vay (LOAN_FUND)")
								.description("Hệ thống cảnh báo đỏ trên Dashboard khi số dư Quỹ giải ngân tụt xuống dưới mức này.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("FUND_PAYROLL_MIN_ALERT")
								.settingValue("500000000")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.FUND_ALERT)
								.valueType(com.mypay.employee_service.entities.SettingValueType.CURRENCY)
								.displayName("Ngưỡng cảnh báo an toàn Quỹ chi trả lương (PAYROLL_FUND)")
								.description("Cảnh báo thiếu hụt thanh khoản khi chuẩn bị phê duyệt kỳ trả lương toàn công ty.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),

						// 5. NHÓM BẢO TRÌ HỆ THỐNG
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("SYSTEM_MAINTENANCE_MODE")
								.settingValue("false")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.MAINTENANCE)
								.valueType(com.mypay.employee_service.entities.SettingValueType.BOOLEAN)
								.displayName("Chế độ bảo trì toàn hệ thống")
								.description("Tạm ngừng toàn bộ thao tác giao dịch của khách hàng khi nâng cấp định kỳ.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build(),
						com.mypay.employee_service.entities.SystemSetting.builder()
								.settingKey("PAYMENT_GATEWAY_MAINTENANCE")
								.settingValue("false")
								.settingGroup(com.mypay.employee_service.entities.SettingGroup.MAINTENANCE)
								.valueType(com.mypay.employee_service.entities.SettingValueType.BOOLEAN)
								.displayName("Bảo trì cổng thanh toán ngân hàng")
								.description("Tạm ngừng luồng Nạp / Rút tiền liên ngân hàng khi đối tác ngân hàng bảo trì.")
								.updatedBy("system")
								.updatedAt(LocalDateTime.now())
								.build()
				);
				settingRepo.saveAll(defaultSettings);

				// Khởi tạo audit log mẫu
				auditRepo.save(com.mypay.employee_service.entities.AdminAuditLog.builder()
						.actorUsername("admin")
						.actorRole("ADMIN")
						.action("INIT_SYSTEM_SETTINGS")
						.targetEntity("SystemSetting")
						.targetKey("ALL")
						.oldValue("EMPTY")
						.newValue("INITIALIZED_15_KEYS")
						.ipAddress("127.0.0.1")
						.reason("Khởi tạo bộ tham số cấu hình mặc định chuẩn vận hành tài chính MyPay")
						.createdAt(LocalDateTime.now().minusDays(1))
						.build());

				System.out.println(">>> Đã khởi tạo thành công 15 tham số Cấu hình Hệ thống và Nhật ký Kiểm toán ban đầu!");
			}
		};
	}
}
