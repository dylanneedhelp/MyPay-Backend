//package com.mypay.payment_service.clients;
//
//import com.mypay.payment_service.dtos.response.ApiResponse;
//import org.springframework.cloud.openfeign.FeignClient;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//
//import java.util.Map;
//
//@FeignClient(name = "notification-service", url = "${mypay.services.notification-uri:http://localhost:8084}")
//public interface NotificationServiceClient {
//
//    @PostMapping("/api/v1/internal/notifications/send")
//    ApiResponse<String> sendNotification(@RequestBody Map<String, Object> request);
//}