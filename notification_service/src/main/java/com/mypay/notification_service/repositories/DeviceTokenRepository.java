package com.mypay.notification_service.repositories;

import com.mypay.notification_service.entities.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, String> {
    Optional<DeviceToken> findByAccountId(String accountId);
}