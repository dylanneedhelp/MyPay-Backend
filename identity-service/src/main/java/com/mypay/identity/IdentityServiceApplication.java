package com.mypay.identity;

import com.mypay.identity.entities.Role;
import com.mypay.identity.enums.AccountStatus;
import com.mypay.identity.repositories.RoleRepository;
import com.mypay.identity.repositories.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@SpringBootApplication
public class IdentityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(IdentityServiceApplication.class, args);
	}

	@Bean
	ApplicationRunner dataSeeding(RoleRepository roleRepository,
	                              UserRepository userRepository,
	                              EntityManager entityManager,
	                              TransactionTemplate transactionTemplate) {
		return args -> {
			PasswordEncoder encoder = new BCryptPasswordEncoder();

			transactionTemplate.execute(status -> {
				// 1. TẠO CÁC ROLE (Dùng save bình thường vì Role không dùng UUID tự sinh)
				if (roleRepository.count() == 0) {
					roleRepository.save(Role.builder().roleId("ADMIN").roleName("Quản trị viên").description("Toàn quyền hệ thống").build());
					roleRepository.save(Role.builder().roleId("APPRAISER").roleName("Nhân viên Thẩm định").description("Thẩm định hồ sơ và định giá tài sản").build());
					roleRepository.save(Role.builder().roleId("APPROVER").roleName("Quản lý Tín dụng").description("Duyệt hồ sơ vay vốn").build());
					roleRepository.save(Role.builder().roleId("ACCOUNTANT").roleName("Kế toán").description("Quản lý quỹ và giải ngân").build());
					roleRepository.save(Role.builder().roleId("USER").roleName("Khách hàng").description("Người dùng cuối").build());

					System.out.println(">>> Đã nạp thành công bộ 5 quyền chuẩn nghiệp vụ MyPay!");
				}

				// 2. TẠO CÁC TÀI KHOẢN TEST BẰNG NATIVE QUERY (Bypass Hibernate Lifecycle)
				// 2. TẠO CÁC TÀI KHOẢN TEST BẰNG NATIVE QUERY (Bypass Hibernate Lifecycle)
				if (userRepository.count() == 0) {
					String defaultPass = encoder.encode("Aa@123");
					Object activeStatus = AccountStatus.ACTIVE.name();
					Object lockedStatus = AccountStatus.LOCKED.name();

					// 4 Nhân sự cốt lõi
					insertUser(entityManager, "EMP-ADMIN-001", "admin", defaultPass, "admin@mypay.com", "Trần Giám Đốc", "ADMIN", activeStatus, false, LocalDateTime.now().minusMonths(6));
					insertUser(entityManager, "EMP-APPRAISER-001", "appraiser", defaultPass, "appraiser@mypay.com", "Lê Thẩm Định", "APPRAISER", activeStatus, false, LocalDateTime.now().minusMonths(6));
					insertUser(entityManager, "EMP-APPROVER-001", "approver", defaultPass, "approver@mypay.com", "Phạm Phê Duyệt", "APPROVER", activeStatus, false, LocalDateTime.now().minusYears(1));
					insertUser(entityManager, "EMP-ACCOUNTANT-001", "accountant", defaultPass, "accountant@mypay.com", "Nguyễn Kế Toán", "ACCOUNTANT", activeStatus, false, LocalDateTime.now().minusMonths(3));

					// 5 Khách hàng nghiệp vụ
					insertUser(entityManager, "CUS-USER-001", "user", defaultPass, "customer1@gmail.com", "Khách Hàng Test 01", "USER", activeStatus, false, LocalDateTime.now().minusMonths(6));
					insertUser(entityManager, "CUS-USER-002", "user2", defaultPass, "customer2@gmail.com", "Trần Thị Mai Anh", "USER", activeStatus, false, LocalDateTime.now().minusMonths(4));
					insertUser(entityManager, "CUS-USER-003", "user3", defaultPass, "customer3@gmail.com", "Lê Hoàng Long", "USER", activeStatus, false, LocalDateTime.now().minusMonths(3));
					insertUser(entityManager, "CUS-USER-004", "user4", defaultPass, "customer4@gmail.com", "Hoàng Văn Tân", "USER", activeStatus, false, LocalDateTime.now().minusDays(2));
					insertUser(entityManager, "CUS-USER-005", "user5", defaultPass, "customer5@gmail.com", "Đỗ Thị Bị Khóa", "USER", lockedStatus, true, LocalDateTime.now().minusYears(1));

					// 7 Khách hàng đăng ký trong 7 ngày gần nhất (02/09 -> 08/09/2026) để vẽ biểu đồ tăng trưởng
					String[] newNames = {"Phan Bảo Nam", "Vũ Thùy Linh", "Đặng Quốc Huy", "Ngô Bích Ngọc", "Bùi Minh Trí", "Dương Thu Hà", "Trịnh Tiến Dũng"};
					for (int i = 6; i >= 0; i--) {
						int idx = 6 - i;
						String uid = String.format("CUS-USER-%03d", 6 + idx);
						String uname = "user" + (6 + idx);
						LocalDateTime regDate = LocalDateTime.now().minusDays(i);
						insertUser(entityManager, uid, uname, defaultPass, uname + "@gmail.com", newNames[idx], "USER", activeStatus, false, regDate);
					}

					System.out.println(">>> Đã nạp thành công 16 tài khoản test chuẩn MyPay! Pass chung: Aa@123");
				}
				return null;
			});
		};
	}

	// Hàm Helper để ép hệ thống thực thi lệnh INSERT bất chấp cấu hình ID
	private void insertUser(EntityManager em, String id, String username, String pass, String email, String fullName, String roleId, Object status, boolean isLocked, LocalDateTime createdAt) {
		// Chèn vào bảng accounts
		em.createNativeQuery("INSERT INTO accounts (id, username, password, email, full_name, is_active, status, created_at, updated_at, failed_login_attempts, is_locked) " +
						"VALUES (?, ?, ?, ?, ?, true, ?, ?, ?, 0, ?)")
				.setParameter(1, id)
				.setParameter(2, username)
				.setParameter(3, pass)
				.setParameter(4, email)
				.setParameter(5, fullName)
				.setParameter(6, status)
				.setParameter(7, createdAt != null ? createdAt : LocalDateTime.now())
				.setParameter(8, LocalDateTime.now())
				.setParameter(9, isLocked)
				.executeUpdate();

		// Chèn vào bảng trung gian account_roles
		em.createNativeQuery("INSERT INTO account_roles (account_id, role_id) VALUES (?, ?)")
				.setParameter(1, id)
				.setParameter(2, roleId)
				.executeUpdate();
	}
}