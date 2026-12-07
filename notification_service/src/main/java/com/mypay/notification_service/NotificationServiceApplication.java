package com.mypay.notification_service;

import com.mypay.notification_service.entities.NotificationRecord;
import com.mypay.notification_service.repositories.NotificationRecordRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableCaching
public class NotificationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationServiceApplication.class, args);
	}

	@Bean
	CommandLineRunner seedNotifications(NotificationRecordRepository notificationRepository) {
		return args -> {
			if (notificationRepository.count() > 0) {
				return;
			}

			List<NotificationRecord> notifications = List.of(
					// CUS-USER-001
					NotificationRecord.builder()
							.accountId("CUS-USER-001")
							.title("Xác thực danh tính (eKYC) thành công")
							.message("Hồ sơ xác thực eKYC của bạn đã được phê duyệt. Hạn mức tín dụng tối đa của bạn đã được kích hoạt.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 8, 10, 10, 0, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-001")
							.title("Giải ngân khoản vay LOAN-001 thành công")
							.message("Khoản vay tiêu dùng tín chấp 20.000.000đ của bạn đã được giải ngân thành công vào ví MyPay.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 8, 15, 9, 0, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-001")
							.title("Thanh toán kỳ hạn 1 thành công")
							.message("Bạn đã thanh toán thành công kỳ 1 khoản vay LOAN-001 với số tiền 5.000.000đ.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 9, 1, 14, 30, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-001")
							.title("Nhắc hạn thanh toán kỳ 2")
							.message("Kỳ thanh toán tiếp theo của khoản vay LOAN-001 sẽ đến hạn vào ngày 15/09/2026. Vui lòng kiểm tra số dư ví.")
							.isRead(false)
							.createdAt(LocalDateTime.of(2026, 9, 8, 8, 0, 0))
							.build(),

					// CUS-USER-002
					NotificationRecord.builder()
							.accountId("CUS-USER-002")
							.title("Xác thực danh tính (eKYC) thành công")
							.message("Hồ sơ eKYC của quý khách đã được phê duyệt thành công.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 8, 12, 14, 0, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-002")
							.title("Giải ngân khoản vay LOAN-002 thành công")
							.message("Khoản vay mua xe máy 50.000.000đ đã được giải ngân vào ví MyPay.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 8, 20, 10, 15, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-002")
							.title("Thông báo quá hạn thanh toán kỳ 1")
							.message("Khoản vay LOAN-002 đã quá hạn thanh toán 5 ngày (Nhóm nợ 2 - Nợ cần chú ý). Vui lòng thanh toán số tiền 4.500.000đ ngay để tránh phát sinh phí phạt.")
							.isRead(false)
							.createdAt(LocalDateTime.of(2026, 9, 6, 9, 0, 0))
							.build(),

					// CUS-USER-003
					NotificationRecord.builder()
							.accountId("CUS-USER-003")
							.title("Cảnh báo nợ xấu (Nhóm 3)")
							.message("Khoản vay LOAN-003 của quý khách đã quá hạn 45 ngày và chuyển sang Nhóm nợ 3 (Nợ dưới tiêu chuẩn). Đề nghị liên hệ bộ phận thu hồi nợ MyPay.")
							.isRead(false)
							.createdAt(LocalDateTime.of(2026, 9, 5, 11, 0, 0))
							.build(),

					// CUS-USER-004
					NotificationRecord.builder()
							.accountId("CUS-USER-004")
							.title("Chào mừng đến với MyPay")
							.message("Tài khoản của bạn đã được tạo. Vui lòng hoàn thành xác thực eKYC để kích hoạt các tính năng vay vốn.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 9, 5, 9, 30, 0))
							.build(),
					NotificationRecord.builder()
							.accountId("CUS-USER-004")
							.title("Hồ sơ eKYC đang được xử lý")
							.message("Hồ sơ xác thực eKYC của bạn đang được thẩm định. Chúng tôi sẽ thông báo kết quả trong vòng 24 giờ làm việc.")
							.isRead(false)
							.createdAt(LocalDateTime.of(2026, 9, 5, 10, 0, 0))
							.build(),

					// CUS-USER-005
					NotificationRecord.builder()
							.accountId("CUS-USER-005")
							.title("Cảnh báo nợ nhóm 5 & Khóa tài khoản")
							.message("Khoản vay LOAN-005 của quý khách đã quá hạn 210 ngày (Nợ có khả năng mất vốn). Tài khoản của quý khách đã bị tạm khóa và hồ sơ được chuyển sang bộ phận pháp lý.")
							.isRead(false)
							.createdAt(LocalDateTime.of(2026, 9, 2, 16, 0, 0))
							.build(),

					// EMP-001
					NotificationRecord.builder()
							.accountId("EMP-001")
							.title("Thông báo chi trả lương tháng 08/2026")
							.message("Lương tháng 08/2026 số tiền 51.487.273đ đã được giải ngân vào tài khoản ngân hàng của bạn.")
							.isRead(true)
							.createdAt(LocalDateTime.of(2026, 9, 5, 16, 45, 0))
							.build()
			);

			notificationRepository.saveAll(notifications);
			System.out.println(">>> [NotificationService] Seeded " + notifications.size() + " realistic notification records.");
		};
	}
}
