package com.mypay.loan_service.configuration; // Hoặc payment_service.configuration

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

    // 1. Tên của Bưu cục trung tâm (Exchange)
    public static final String EXCHANGE_NAME = "mypay_direct_exchange";

    // 2. Hàng đợi (Queue) dành cho Payment Service lắng nghe lệnh yêu cầu trừ tiền
    public static final String PAYMENT_REPAY_QUEUE = "payment.repay.queue";
    public static final String PAYMENT_REPAY_ROUTING_KEY = "payment.repay.req";

    // 3. Hàng đợi (Queue) dành cho Loan Service lắng nghe kết quả trừ tiền từ Payment trả về
    public static final String LOAN_REPAY_RESULT_QUEUE = "loan.repay.result.queue";
    public static final String LOAN_REPAY_RESULT_ROUTING_KEY = "loan.repay.res";

    public static final String PAYMENT_DISBURSE_QUEUE = "payment.disburse.queue";
    public static final String PAYMENT_DISBURSE_ROUTING_KEY = "payment.disburse.req";

    public static final String LOAN_DISBURSE_RESULT_QUEUE = "loan.disburse.result.queue";
    public static final String LOAN_DISBURSE_RESULT_ROUTING_KEY = "loan.disburse.res";

    public static final String NOTIFICATION_ROUTING_KEY = "notification.req";

    // --- KHỞI TẠO CÁC BEAN CHO RABBITMQ ---

    @Bean
    public DirectExchange mypayExchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue paymentRepayQueue() {
        return new Queue(PAYMENT_REPAY_QUEUE, true); // true: Lưu Queue xuống ổ cứng chống mất khi sập
    }

    @Bean
    public Queue loanRepayResultQueue() {
        return new Queue(LOAN_REPAY_RESULT_QUEUE, true);
    }

    @Bean
    public Queue paymentDisburseQueue() { return new Queue(PAYMENT_DISBURSE_QUEUE, true); }

    @Bean
    public Queue loanDisburseResultQueue() { return new Queue(LOAN_DISBURSE_RESULT_QUEUE, true); }



    // Liên kết Queue Payment vào Exchange
    @Bean
    public Binding bindingPaymentRepay(Queue paymentRepayQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(paymentRepayQueue).to(mypayExchange).with(PAYMENT_REPAY_ROUTING_KEY);
    }

    // Liên kết Queue Loan vào Exchange
    @Bean
    public Binding bindingLoanRepayResult(Queue loanRepayResultQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(loanRepayResultQueue).to(mypayExchange).with(LOAN_REPAY_RESULT_ROUTING_KEY);
    }

    @Bean
    public Binding bindingPaymentDisburse(Queue paymentDisburseQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(paymentDisburseQueue).to(mypayExchange).with(PAYMENT_DISBURSE_ROUTING_KEY);
    }

    @Bean
    public Binding bindingLoanDisburseResult(Queue loanDisburseResultQueue, DirectExchange mypayExchange) {
        return BindingBuilder.bind(loanDisburseResultQueue).to(mypayExchange).with(LOAN_DISBURSE_RESULT_ROUTING_KEY);
    }

    // Quan trọng nhất: Cấu hình Converter để Spring tự động biến Object Java thành chuỗi JSON và ngược lại
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}