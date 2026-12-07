package com.mypay.notification_service.repositories;

import com.mypay.notification_service.entities.NotificationRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord,String> {
    Page<NotificationRecord> findByAccountIdOrderByCreatedAtDesc(String accountId, Pageable pageable);
}
