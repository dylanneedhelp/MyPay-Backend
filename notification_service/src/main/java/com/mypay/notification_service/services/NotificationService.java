package com.mypay.notification_service.services;

import com.mypay.notification_service.Exception.AppException;
import com.mypay.notification_service.Exception.ErrorCode;
import com.mypay.notification_service.configuration.RabbitMQConfig;
import com.mypay.notification_service.dtos.message.NotificationMessage;
import com.mypay.notification_service.dtos.request.DiscordWebhookRequest;
import com.mypay.notification_service.dtos.request.ExpoPushRequest;
import com.mypay.notification_service.dtos.request.NotificationRequest;
import com.mypay.notification_service.dtos.response.NotificationResponse;
import com.mypay.notification_service.entities.DeviceToken;
import com.mypay.notification_service.entities.NotificationRecord;
import com.mypay.notification_service.repositories.DeviceTokenRepository;
import com.mypay.notification_service.repositories.NotificationRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRecordRepository notificationRepository;
    private final DeviceTokenRepository deviceTokenRepository;

    // Khởi tạo công cụ bắn HTTP Request
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${mypay.webhook.discord-url}")
    private String discordWebhookUrl;

    @Transactional
    public void markAsRead(String notificationId, String accountId) {
        NotificationRecord record = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION)); // Bạn có thể tạo mã lỗi NOTIFICATION_NOT_FOUND

        if (!record.getAccountId().equals(accountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        record.setIsRead(true);
        notificationRepository.save(record);
    }

    @Transactional
    public String sendNotification(NotificationRequest request) {
        // 1. Lưu thông báo vào Database trước để lưu vết
        NotificationRecord record = NotificationRecord.builder()
                .accountId(request.getAccountId())
                .title(request.getTitle())
                .message(request.getMessage())
                .build();
        notificationRepository.save(record);

        deviceTokenRepository.findByAccountId(request.getAccountId()).ifPresent(device -> {
            try {
                ExpoPushRequest expoMessage = ExpoPushRequest.builder()
                        .to(device.getToken())
                        .title(request.getTitle())
                        .body(request.getMessage())
                        .build();

                // Gọi API của Expo để push thông báo xuống điện thoại
                restTemplate.postForEntity("https://exp.host/--/api/v2/push/send", expoMessage, String.class);
                log.info("Đã bắn Push Notification tới máy di động của user: {}", request.getAccountId());
            } catch (Exception e) {
                log.error("Lỗi khi bắn Push Notification tới Expo: {}", e.getMessage());
            }
        });

        // 2. Định dạng tin nhắn bắn sang Discord (Discord yêu cầu JSON có trường "content")
        try {
            if (discordWebhookUrl != null && !discordWebhookUrl.isEmpty() && !discordWebhookUrl.contains("your_webhook_id")) {


                // Trình bày tin nhắn cho đẹp
                String content = "🔔 **" + request.getTitle() + "**\n" +
                        "👤 Khách hàng ID: `" + request.getAccountId() + "`\n" +
                        "💬 Nội dung: *" + request.getMessage() + "*";

                DiscordWebhookRequest discordMessage = DiscordWebhookRequest.builder()
                        .content(content)
                        .build();

                // Bắn Request POST tới Discord
                restTemplate.postForEntity(discordWebhookUrl, discordMessage, String.class);
                log.info("Đã bắn Webhook thông báo thành công cho accountId: {}", request.getAccountId());
            }
        } catch (Exception e) {
            // Lỗi bắn Webhook bên thứ 3 (như rớt mạng) không được làm hỏng luồng code chính
            log.error("Lỗi khi bắn Webhook Discord: {}", e.getMessage());
        }

        return "Lưu và gửi thông báo thành công!";
    }
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void handleNotificationEvent(NotificationMessage message) {
        log.info("Bắt được event bắn thông báo cho Account: {}", message.getAccountId());

        NotificationRequest request = new NotificationRequest();
        request.setAccountId(message.getAccountId());
        request.setTitle(message.getTitle());
        request.setMessage(message.getMessage());

        // Tái sử dụng lại logic gửi thông báo và bắn Discord cũ của bạn
        this.sendNotification(request);
    }
    public Page<NotificationResponse> getMyNotifications(String accountId,int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationRecord> records = notificationRepository.findByAccountIdOrderByCreatedAtDesc(accountId,pageable);

        return records.map(record -> NotificationResponse.builder()
                .id(record.getId())
                .title(record.getTitle())
                .message(record.getMessage())
                .isRead(record.getIsRead())
                .createdAt(record.getCreatedAt())
                .build());
    }
    @Transactional
    public String saveDeviceToken(String accountId, String token) {
        DeviceToken deviceToken = deviceTokenRepository.findByAccountId(accountId)
                .orElse(DeviceToken.builder().accountId(accountId).build());

        deviceToken.setToken(token);
        deviceToken.setUpdatedAt(LocalDateTime.now());
        deviceTokenRepository.save(deviceToken);

        return "Lưu Device Token thành công!";
    }
}