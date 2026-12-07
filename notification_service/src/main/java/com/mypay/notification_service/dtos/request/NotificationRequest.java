package com.mypay.notification_service.dtos.request;

import lombok.Data;

@Data
public class NotificationRequest {
    private String accountId;
    private String title;
    private String message;
}