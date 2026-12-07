package com.mypay.customer_service;

import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.KycProfile;
import com.mypay.customer_service.entities.LinkedBankAccount;
import com.mypay.customer_service.entities.Wallet;
import com.mypay.customer_service.repositories.CustomerRepository;
import com.mypay.customer_service.repositories.KycProfileRepository;
import com.mypay.customer_service.repositories.LinkedBankAccountRepository;
import com.mypay.customer_service.repositories.WalletRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@EnableCaching
@SpringBootApplication
public class CustomerServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CustomerServiceApplication.class, args);
	}

	@Bean
	CommandLineRunner seedCustomerData(CustomerRepository customerRepo,
	                                  WalletRepository walletRepo,
	                                  LinkedBankAccountRepository bankRepo,
	                                  KycProfileRepository kycRepo) {
		return args -> {
			if (customerRepo.count() == 0) {
				// 1. Khách hàng 1: CUS-USER-001 (Đã eKYC, Ví 10M, MB Bank)
				Customer c1 = customerRepo.save(Customer.builder()
						.accountId("CUS-USER-001")
						.fullName("Khách Hàng Test 01")
						.phoneNumber("0901234567")
						.dob(LocalDate.of(1995, 5, 20))
						.gender("MALE")
						.address("123 Phố Huế, Hai Bà Trưng, Hà Nội")
						.createdAt(LocalDateTime.now().minusMonths(6))
						.build());

				Wallet w1 = walletRepo.save(Wallet.builder()
						.customer(c1)
						.balance(new BigDecimal("10000000"))
						.frozenBalance(BigDecimal.ZERO)
						.currency("VND")
						.tier("STANDARD")
						.status("ACTIVE")
						.build());

				bankRepo.save(LinkedBankAccount.builder()
						.wallet(w1)
						.bankCode("MB")
						.accountNumber("0901234567")
						.accountName("KHACH HANG TEST 01")
						.isPrimary(true)
						.linkedAt(LocalDateTime.now().minusMonths(6))
						.build());

				kycRepo.save(KycProfile.builder()
						.customer(c1)
						.idCardNumber("001095012345")
						.frontImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_front.jpg")
						.backImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_back.jpg")
						.faceVideoUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/face_selfie.mp4")
						.status("APPROVED")
						.submitAt(LocalDateTime.now().minusMonths(6))
						.verifiedAt(LocalDateTime.now().minusMonths(6))
						.reviewedBy("EMP-APPRAISER-001")
						.reviewerName("Lê Thẩm Định")
						.build());

				// 2. Khách hàng 2: CUS-USER-002 (Đã eKYC, Ví 5M, VCB)
				Customer c2 = customerRepo.save(Customer.builder()
						.accountId("CUS-USER-002")
						.fullName("Trần Thị Mai Anh")
						.phoneNumber("0908889991")
						.dob(LocalDate.of(1998, 10, 12))
						.gender("FEMALE")
						.address("45 Lê Duẩn, Quận 1, TP. Hồ Chí Minh")
						.createdAt(LocalDateTime.now().minusMonths(4))
						.build());

				Wallet w2 = walletRepo.save(Wallet.builder()
						.customer(c2)
						.balance(new BigDecimal("5000000"))
						.frozenBalance(BigDecimal.ZERO)
						.currency("VND")
						.tier("VIP")
						.status("ACTIVE")
						.build());

				bankRepo.save(LinkedBankAccount.builder()
						.wallet(w2)
						.bankCode("VCB")
						.accountNumber("001100987654")
						.accountName("TRAN THI MAI ANH")
						.isPrimary(true)
						.linkedAt(LocalDateTime.now().minusMonths(4))
						.build());

				kycRepo.save(KycProfile.builder()
						.customer(c2)
						.idCardNumber("079198098765")
						.frontImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_front.jpg")
						.backImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_back.jpg")
						.faceVideoUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/face_selfie.mp4")
						.status("APPROVED")
						.submitAt(LocalDateTime.now().minusMonths(4))
						.verifiedAt(LocalDateTime.now().minusMonths(4))
						.reviewedBy("EMP-APPRAISER-001")
						.reviewerName("Lê Thẩm Định")
						.build());

				// 3. Khách hàng 3: CUS-USER-003 (Đã eKYC, Ví 2M, TCB)
				Customer c3 = customerRepo.save(Customer.builder()
						.accountId("CUS-USER-003")
						.fullName("Lê Hoàng Long")
						.phoneNumber("0912334455")
						.dob(LocalDate.of(1992, 3, 15))
						.gender("MALE")
						.address("88 Nguyễn Văn Linh, Hải Châu, Đà Nẵng")
						.createdAt(LocalDateTime.now().minusMonths(3))
						.build());

				Wallet w3 = walletRepo.save(Wallet.builder()
						.customer(c3)
						.balance(new BigDecimal("2000000"))
						.frozenBalance(BigDecimal.ZERO)
						.currency("VND")
						.tier("STANDARD")
						.status("ACTIVE")
						.build());

				bankRepo.save(LinkedBankAccount.builder()
						.wallet(w3)
						.bankCode("TCB")
						.accountNumber("190288776655")
						.accountName("LE HOANG LONG")
						.isPrimary(true)
						.linkedAt(LocalDateTime.now().minusMonths(3))
						.build());

				kycRepo.save(KycProfile.builder()
						.customer(c3)
						.idCardNumber("048092055667")
						.frontImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_front.jpg")
						.backImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_back.jpg")
						.faceVideoUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/face_selfie.mp4")
						.status("APPROVED")
						.submitAt(LocalDateTime.now().minusMonths(3))
						.verifiedAt(LocalDateTime.now().minusMonths(3))
						.reviewedBy("EMP-APPRAISER-001")
						.reviewerName("Lê Thẩm Định")
						.build());

				// 4. Khách hàng 4: CUS-USER-004 (MỚI ĐĂNG KÝ, eKYC PENDING, CHƯA VAY, VÍ 0Đ)
				Customer c4 = customerRepo.save(Customer.builder()
						.accountId("CUS-USER-004")
						.fullName("Hoàng Văn Tân")
						.phoneNumber("0934556677")
						.dob(LocalDate.of(2001, 8, 22))
						.gender("MALE")
						.address("12 Cầu Giấy, Hà Nội")
						.createdAt(LocalDateTime.now().minusDays(2))
						.build());

				walletRepo.save(Wallet.builder()
						.customer(c4)
						.balance(BigDecimal.ZERO)
						.frozenBalance(BigDecimal.ZERO)
						.currency("VND")
						.tier("STANDARD")
						.status("ACTIVE")
						.build());

				kycRepo.save(KycProfile.builder()
						.customer(c4)
						.idCardNumber("034099112233")
						.frontImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_front_pending.jpg")
						.backImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_back_pending.jpg")
						.faceVideoUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/face_selfie.mp4")
						.status("PENDING") // Chờ Thẩm Định Viên duyệt
						.submitAt(LocalDateTime.now().minusDays(2))
						.build());

				// 5. Khách hàng 5: CUS-USER-005 (BỊ KHÓA DO NỢ XẤU NHÓM 5 MẤT VỐN)
				Customer c5 = customerRepo.save(Customer.builder()
						.accountId("CUS-USER-005")
						.fullName("Đỗ Thị Bị Khóa")
						.phoneNumber("0977665544")
						.dob(LocalDate.of(1990, 1, 10))
						.gender("FEMALE")
						.address("99 Quang Trung, Hà Đông, Hà Nội")
						.createdAt(LocalDateTime.now().minusYears(1))
						.build());

				walletRepo.save(Wallet.builder()
						.customer(c5)
						.balance(BigDecimal.ZERO)
						.frozenBalance(BigDecimal.ZERO)
						.currency("VND")
						.tier("STANDARD")
						.status("BLOCKED") // Ví bị khóa
						.build());

				kycRepo.save(KycProfile.builder()
						.customer(c5)
						.idCardNumber("001190088999")
						.frontImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_front.jpg")
						.backImageUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/id_back.jpg")
						.faceVideoUrl("https://res.cloudinary.com/p29xapiv/image/upload/v1/samples/face_selfie.mp4")
						.status("APPROVED")
						.submitAt(LocalDateTime.now().minusYears(1))
						.verifiedAt(LocalDateTime.now().minusYears(1))
						.reviewedBy("EMP-APPRAISER-001")
						.reviewerName("Lê Thẩm Định")
						.build());

				System.out.println(">>> Đã nạp thành công 5 Khách Hàng, Hồ sơ eKYC (Approved & Pending), Ví điện tử và Tài khoản ngân hàng liên kết!");
			}
		};
	}

	@Bean
	CommandLineRunner seedSupportTicketData(
			com.mypay.customer_service.repositories.SupportTicketRepository ticketRepo,
			com.mypay.customer_service.repositories.TicketMessageRepository messageRepo) {
		return args -> {
			if (ticketRepo.count() == 0) {
				// Ticket 1: Khách hàng CUS-USER-001 - Vấn đề giải ngân (IN_PROGRESS)
				com.mypay.customer_service.entities.SupportTicket t1 = ticketRepo.save(
						com.mypay.customer_service.entities.SupportTicket.builder()
								.ticketCode("TK-20260908-001")
								.accountId("CUS-USER-001")
								.customerName("Khách Hàng Test 01")
								.customerPhone("0901234567")
								.category(com.mypay.customer_service.entities.enums.TicketCategory.DISBURSEMENT_LOAN)
								.priority(com.mypay.customer_service.entities.enums.TicketPriority.HIGH)
								.status(com.mypay.customer_service.entities.enums.TicketStatus.IN_PROGRESS)
								.subject("Thắc mắc thời gian giải ngân khoản vay LOAN-001 vào Ví")
								.description("Tôi đã ký hợp đồng vay điện tử thành công vào sáng hôm qua nhưng chưa thấy tiền vào Ví MyPay. Nhờ bộ phận hỗ trợ kiểm tra giúp tiến độ giải ngân ạ.")
								.assignedTo("Lê Thẩm Định")
								.createdAt(LocalDateTime.now().minusDays(1))
								.updatedAt(LocalDateTime.now().minusHours(3))
								.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t1.getId())
						.senderId("CUS-USER-001")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.CUSTOMER)
						.senderName("Khách Hàng Test 01")
						.message("Tôi đã ký hợp đồng vay điện tử thành công vào sáng hôm qua nhưng chưa thấy tiền vào Ví MyPay. Nhờ bộ phận hỗ trợ kiểm tra giúp tiến độ giải ngân ạ.")
						.createdAt(LocalDateTime.now().minusDays(1))
						.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t1.getId())
						.senderId("EMP-APPRAISER-001")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.SUPPORT)
						.senderName("Lê Thẩm Định (CSKH MyPay)")
						.message("Chào anh/chị, hồ sơ vay LOAN-001 của anh/chị đã được phê duyệt và đang nằm trong hàng đợi Kế toán đối soát hạn mức giải ngân. Tiền dự kiến vào ví trong buổi chiều hôm nay.")
						.createdAt(LocalDateTime.now().minusHours(5))
						.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t1.getId())
						.senderId("CUS-USER-001")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.CUSTOMER)
						.senderName("Khách Hàng Test 01")
						.message("Vâng cảm ơn cán bộ hỗ trợ, mình sẽ đợi thông báo từ ví nhé.")
						.createdAt(LocalDateTime.now().minusHours(3))
						.build());

				// Ticket 2: Khách hàng CUS-USER-002 - Nạp tiền ví bị treo (RESOLVED)
				com.mypay.customer_service.entities.SupportTicket t2 = ticketRepo.save(
						com.mypay.customer_service.entities.SupportTicket.builder()
								.ticketCode("TK-20260908-002")
								.accountId("CUS-USER-002")
								.customerName("Trần Thị Mai Anh")
								.customerPhone("0908889991")
								.category(com.mypay.customer_service.entities.enums.TicketCategory.TRANSACTION_ISSUE)
								.priority(com.mypay.customer_service.entities.enums.TicketPriority.MEDIUM)
								.status(com.mypay.customer_service.entities.enums.TicketStatus.RESOLVED)
								.subject("Yêu cầu tra soát lệnh nạp tiền ví từ Vietcombank 10.000.000 VND")
								.description("Tôi thực hiện nạp 10.000.000 VND từ ngân hàng Vietcombank vào ví lúc 14:20 nhưng ứng dụng báo đang xử lý. Tôi đã bị trừ tiền tài khoản ngân hàng.")
								.assignedTo("Nguyễn Kế Toán")
								.resolutionNote("Đã đối soát cổng Vietcombank thành công. Lệnh nạp 10.000.000 VND đã được khớp và ghi có vào số dư ví khách hàng.")
								.createdAt(LocalDateTime.now().minusDays(1).minusHours(4))
								.updatedAt(LocalDateTime.now().minusHours(6))
								.resolvedAt(LocalDateTime.now().minusHours(6))
								.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t2.getId())
						.senderId("CUS-USER-002")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.CUSTOMER)
						.senderName("Trần Thị Mai Anh")
						.message("Tôi thực hiện nạp 10.000.000 VND từ ngân hàng Vietcombank vào ví lúc 14:20 nhưng ứng dụng báo đang xử lý. Tôi đã bị trừ tiền tài khoản ngân hàng.")
						.createdAt(LocalDateTime.now().minusDays(1).minusHours(4))
						.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t2.getId())
						.senderId("EMP-ACCOUNTANT-001")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.SUPPORT)
						.senderName("Nguyễn Kế Toán (MyPay)")
						.message("Chào chị Mai Anh, Kế toán đã tiếp nhận và khớp thành công giao dịch nạp tiền 10.000.000 VND vào ví của chị. Chị vui lòng kiểm tra lại số dư.")
						.createdAt(LocalDateTime.now().minusHours(6))
						.build());

				// Ticket 3: Khách hàng CUS-USER-004 - Khiếu nại eKYC chậm duyệt (OPEN)
				com.mypay.customer_service.entities.SupportTicket t3 = ticketRepo.save(
						com.mypay.customer_service.entities.SupportTicket.builder()
								.ticketCode("TK-20260909-003")
								.accountId("CUS-USER-004")
								.customerName("Phạm Văn Khách Mới")
								.customerPhone("0912334455")
								.category(com.mypay.customer_service.entities.enums.TicketCategory.EKYC_VERIFICATION)
								.priority(com.mypay.customer_service.entities.enums.TicketPriority.MEDIUM)
								.status(com.mypay.customer_service.entities.enums.TicketStatus.OPEN)
								.subject("Hồ sơ xác thực eKYC đã nộp 2 ngày nhưng vẫn ở trạng thái Chờ duyệt")
								.description("Tôi đã nộp ảnh CCCD mặt trước, mặt sau và video nhận diện nhưng 2 ngày rồi tài khoản vẫn báo PENDING. Xin hỗ trợ duyệt sớm để tôi đăng ký khoản vay tiêu dùng.")
								.createdAt(LocalDateTime.now().minusHours(8))
								.updatedAt(LocalDateTime.now().minusHours(8))
								.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t3.getId())
						.senderId("CUS-USER-004")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.CUSTOMER)
						.senderName("Phạm Văn Khách Mới")
						.message("Tôi đã nộp ảnh CCCD mặt trước, mặt sau và video nhận diện nhưng 2 ngày rồi tài khoản vẫn báo PENDING. Xin hỗ trợ duyệt sớm để tôi đăng ký khoản vay tiêu dùng.")
						.createdAt(LocalDateTime.now().minusHours(8))
						.build());

				// Ticket 4: Khách hàng CUS-USER-005 - Khóa tài khoản nợ xấu (OPEN - URGENT)
				com.mypay.customer_service.entities.SupportTicket t4 = ticketRepo.save(
						com.mypay.customer_service.entities.SupportTicket.builder()
								.ticketCode("TK-20260909-004")
								.accountId("CUS-USER-005")
								.customerName("Đỗ Thị Bị Khóa")
								.customerPhone("0977665544")
								.category(com.mypay.customer_service.entities.enums.TicketCategory.ACCOUNT_SECURITY)
								.priority(com.mypay.customer_service.entities.enums.TicketPriority.URGENT)
								.status(com.mypay.customer_service.entities.enums.TicketStatus.OPEN)
								.subject("Khiếu nại tài khoản bị khóa không đăng nhập được ứng dụng")
								.description("Tài khoản của tôi bị khóa và ứng dụng thông báo tài khoản bị vô hiệu hóa. Tôi muốn biết nguyên nhân và phương án tất toán nợ để mở lại tài khoản.")
								.createdAt(LocalDateTime.now().minusHours(2))
								.updatedAt(LocalDateTime.now().minusHours(2))
								.build());

				messageRepo.save(com.mypay.customer_service.entities.TicketMessage.builder()
						.ticketId(t4.getId())
						.senderId("CUS-USER-005")
						.senderType(com.mypay.customer_service.entities.enums.SenderType.CUSTOMER)
						.senderName("Đỗ Thị Bị Khóa")
						.message("Tài khoản của tôi bị khóa và ứng dụng thông báo tài khoản bị vô hiệu hóa. Tôi muốn biết nguyên nhân và phương án tất toán nợ để mở lại tài khoản.")
						.createdAt(LocalDateTime.now().minusHours(2))
						.build());

				System.out.println(">>> Đã nạp thành công 4 Support Tickets mẫu (OPEN, IN_PROGRESS, RESOLVED) và hội thoại CSKH!");
			}
		};
	}
}
