package com.mypay.statistics_service.configuration;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.DefaultClassMapper;
import org.springframework.amqp.support.converter.MessageConverter;
import java.util.HashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "mypay_direct_exchange";



    public static final String QUEUE_USER_STATS = "user_stats_queue";
    public static final String QUEUE_LOAN_STATS = "loan_stats_queue";
    public static final String QUEUE_PERFORMANCE_STATS = "performance_stats_queue";
    public static final String QUEUE_TRANSACTION_STATS = "transaction.stats.queue";

    public static final String ROUTING_USER_STATS = "user.stats.routing";
    public static final String ROUTING_LOAN_STATS = "loan.stats.routing";
    public static final String ROUTING_PERFORMANCE_STATS = "performance.stats.routing";
    public static final String ROUTING_TRANSACTION_STATS = "transaction.stats.req";

    @Bean
    public DirectExchange mypayExchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue userStatsQueue() {
        return new Queue(QUEUE_USER_STATS, true);
    }

    @Bean
    public Queue loanStatsQueue() {
        return new Queue(QUEUE_LOAN_STATS, true);
    }

    @Bean
    public Queue performanceStatsQueue() {
        return new Queue(QUEUE_PERFORMANCE_STATS, true);
    }

    @Bean
    public Binding bindingUserStats(Queue userStatsQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(userStatsQueue).to(mypayExchange).with(ROUTING_USER_STATS);
    }

    @Bean
    public Binding bindingLoanStats(Queue loanStatsQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(loanStatsQueue).to(mypayExchange).with(ROUTING_LOAN_STATS);
    }

    @Bean
    public Binding bindingPerformanceStats(Queue performanceStatsQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(performanceStatsQueue).to(mypayExchange).with(ROUTING_PERFORMANCE_STATS);
    }

    @Bean
    public Queue transactionStatsQueue() {
        return new Queue(QUEUE_TRANSACTION_STATS, true);
    }

    @Bean
    public Binding bindingTransactionStats(Queue transactionStatsQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(transactionStatsQueue).to(mypayExchange).with(ROUTING_TRANSACTION_STATS);
    }


    // Quan trọng nhất: Cấu hình Converter để Spring tự động biến Object Java thành chuỗi JSON và ngược lại
    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultClassMapper classMapper = new DefaultClassMapper();
        classMapper.setTrustedPackages("*");
        
        Map<String, Class<?>> idClassMapping = new HashMap<>();
        idClassMapping.put("com.mypay.identity.dtos.UserStatsDTO", com.mypay.statistics_service.entities.UserStats.class);
        idClassMapping.put("com.mypay.loan_service.dtos.LoanStatsDTO", com.mypay.statistics_service.entities.LoanStats.class);
        idClassMapping.put("com.mypay.loan_service.dtos.PerformanceStatsDTO", com.mypay.statistics_service.entities.PerformanceStats.class);
        idClassMapping.put("com.mypay.payment_service.dtos.message.TransactionStatsDTO", com.mypay.statistics_service.entities.TransactionStats.class);
        
        classMapper.setIdClassMapping(idClassMapping);
        converter.setClassMapper(classMapper);
        return converter;
    }
}