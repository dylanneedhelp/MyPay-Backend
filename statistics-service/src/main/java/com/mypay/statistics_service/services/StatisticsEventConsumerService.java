package com.mypay.statistics_service.services;

import com.mypay.statistics_service.configuration.RabbitMQConfig;
import com.mypay.statistics_service.entities.LoanStats;
import com.mypay.statistics_service.entities.PerformanceStats;
import com.mypay.statistics_service.entities.TransactionStats;
import com.mypay.statistics_service.entities.UserStats;
import com.mypay.statistics_service.repositories.LoanStatsRepository;
import com.mypay.statistics_service.repositories.PerformanceStatsRepository;
import com.mypay.statistics_service.repositories.TransactionStatsRepository;
import com.mypay.statistics_service.repositories.UserStatsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

// CODE MỚI THÊM: Consumer lắng nghe message từ RabbitMQ và lưu vào Elasticsearch
@Service
@RequiredArgsConstructor
@Slf4j
public class StatisticsEventConsumerService {

    private final UserStatsRepository userStatsRepository;
    private final LoanStatsRepository loanStatsRepository;
    private final PerformanceStatsRepository performanceStatsRepository;
    private final TransactionStatsRepository transactionStatsRepository;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_USER_STATS)
    public void consumeUserStats(UserStats stats) {
        log.info("Received UserStats event for user: {}", stats.getUsername());
        userStatsRepository.save(stats);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_LOAN_STATS)
    public void consumeLoanStats(LoanStats stats) {
        log.info("Received LoanStats event for loan: {}", stats.getLoanId());
        loanStatsRepository.save(stats);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PERFORMANCE_STATS)
    public void consumePerformanceStats(PerformanceStats stats) {
        log.info("Received PerformanceStats event for employee: {}", stats.getEmployeeId());
        performanceStatsRepository.save(stats);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TRANSACTION_STATS)
    public void consumeTransactionStats(TransactionStats stats) {
        log.info("Received TransactionStats event for transaction: {}", stats.getTransactionId());
        transactionStatsRepository.save(stats);
    }
}
