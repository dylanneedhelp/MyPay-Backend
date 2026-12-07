package com.mypay.employee_service.configuration;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "mypay_direct_exchange";



    // --- KHỞI TẠO CÁC BEAN CHO RABBITMQ ---

    @Bean
    public DirectExchange mypayExchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }



    // Quan trọng nhất: Cấu hình Converter để Spring tự động biến Object Java thành chuỗi JSON và ngược lại
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}