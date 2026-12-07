package com.mypay.notification_service.dtos.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExpoPushRequest {
    private String to;
    private String title;
    private String body;
}