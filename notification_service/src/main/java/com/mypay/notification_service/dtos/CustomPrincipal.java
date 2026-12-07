package com.mypay.notification_service.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.security.Principal;

@Getter
@AllArgsConstructor
public class CustomPrincipal implements Principal {
    private String accountId;
    private String username;

    @Override
    public String getName() {
        return this.accountId;
    }
}