package com.mypay.loan_service.jobs;

import com.mypay.loan_service.dtos.message.NotificationMessage;
import com.mypay.loan_service.entities.Loan;
import com.mypay.loan_service.repositories.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j // Dùng để in log ra màn hình console
public class LoanExpirationJob {

    private final LoanRepository loanRepository;
    private final RabbitTemplate rabbitTemplate;
    // cron = "Giây Phút Giờ Ngày Tháng Thứ"
    // "0 0 0 * * ?" nghĩa là: 00:00:00 (nửa đêm) mỗi ngày sẽ chạy 1 lần.
    // (Mẹo lúc test: Nếu bạn muốn test ngay xem code có chạy không, hãy đổi thành "0 * * * * ?" để nó chạy MỖI PHÚT 1 LẦN)

    @Scheduled(cron = "0 0 0 * * ?")
    @Transactional
    public void cancelExpiredLoans() {
        log.info("Bắt đầu quét các khoản vay quá hạn chưa ký hợp đồng...");

        // Tính mốc thời gian: 7 ngày trước so với thời điểm hiện tại
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);

        // Tìm tất cả các khoản vay đang "APPROVED" nhưng đã tồn tại quá 7 ngày
        List<Loan> expiredLoans = loanRepository.findByStatusAndUpdatedAtBefore("APPROVED", sevenDaysAgo);

        if (expiredLoans.isEmpty()) {
            log.info("Không có khoản vay nào quá hạn cần hủy hôm nay.");
            return;
        }

        for (Loan loan : expiredLoans) {
            loan.setStatus("EXPIRED");
            loan.setUpdatedAt(LocalDateTime.now());
            NotificationMessage noti = NotificationMessage.builder()
                    .accountId(loan.getAccountId())
                    .title("Khoản vay tự động hủy")
                    .message("Khoản vay của bạn đã bị hủy tự động do quá 7 ngày bạn không xác nhận hợp đồng.")
                    .build();
            rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);
            log.info("Khoản vay {} đã bị hủy do khách hàng không xác nhận sau 7 ngày.", loan.getId());
        }

        // Lưu toàn bộ danh sách đã sửa xuống DB
        loanRepository.saveAll(expiredLoans);

        log.info("Đã quét và hủy tự động {} khoản vay quá hạn.", expiredLoans.size());
    }
}