package com.mypay.notification_service.configuration;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // 1. Tên của Bưu cục trung tâm (Giữ nguyên giống các service khác)
    public static final String EXCHANGE_NAME = "mypay_direct_exchange";

    // 2. Hàng đợi (Queue) dành riêng cho Notification
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String NOTIFICATION_ROUTING_KEY = "notification.req";

    // --- KHỞI TẠO CÁC BEAN ---

    @Bean
    public DirectExchange mypayExchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue notificationQueue() {
        return new Queue(NOTIFICATION_QUEUE, true); // Lưu xuống ổ cứng
    }

    @Bean
    public Binding bindingNotification(Queue notificationQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(notificationQueue).to(mypayExchange).with(NOTIFICATION_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}