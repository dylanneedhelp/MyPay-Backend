package com.mypay.loan_service.jobs;

import com.mypay.loan_service.dtos.message.NotificationMessage;
import com.mypay.loan_service.entities.RepaymentSchedule;
import com.mypay.loan_service.repositories.RepaymentScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OverdueLoanJob {

    private final RepaymentScheduleRepository scheduleRepository;
    private final RabbitTemplate rabbitTemplate;
    // Chạy vào lúc 00:01:00 mỗi ngày
    @Scheduled(cron = "0 1 0 * * ?")
    @Transactional
    public void scanOverdueLoans() {
        log.info("Bắt đầu quét các khoản nợ quá hạn...");

        // Tìm các hợp đồng có trạng thái UNPAID và dueDate nhỏ hơn ngày hôm nay
        List<RepaymentSchedule> overdueSchedules = scheduleRepository.findByStatusAndDueDateBefore("UNPAID", LocalDate.now());

        if (overdueSchedules.isEmpty()) {
            log.info("Hôm nay không có khoản nợ nào quá hạn.");
            return;
        }

        for (RepaymentSchedule schedule : overdueSchedules) {
            schedule.setStatus("OVERDUE");

            // Tính phí phạt = 5% của dư nợ gốc kỳ này
            BigDecimal penalty = schedule.getPrincipalDue().multiply(new BigDecimal("0.05"));
            schedule.setPenaltyFee(penalty);

            NotificationMessage noti = NotificationMessage.builder()
                    .accountId(schedule.getLoan().getAccountId())
                    .title("Cảnh báo nợ quá hạn")
                    .message("Kỳ hạn " + schedule.getInstallmentNumber() + " đã QUÁ HẠN. Hệ thống đã tính phí phạt " + penalty + " VND. Vui lòng thanh toán ngay!")
                    .build();
            rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);

            log.info("Kỳ hạn {} của khoản vay {} đã bị chuyển sang NỢ QUÁ HẠN. Phí phạt: {}",
                    schedule.getInstallmentNumber(), schedule.getLoan().getId(), penalty);
        }

        scheduleRepository.saveAll(overdueSchedules);
        log.info("Đã xử lý {} kỳ nợ quá hạn.", overdueSchedules.size());
    }
}