package com.mypay.employee_service.services;

import com.mypay.employee_service.dtos.request.AuditLogFilterRequest;
import com.mypay.employee_service.dtos.response.AdminAuditLogResponse;
import com.mypay.employee_service.entities.AdminAuditLog;
import com.mypay.employee_service.repositories.AdminAuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAuditLogService {

    private final AdminAuditLogRepository auditLogRepository;

    /**
     * Ghi nhận một sự kiện kiểm toán quản trị vào cơ sở dữ liệu
     */
    @Transactional
    public AdminAuditLog logAction(
            String actorUsername,
            String actorRole,
            String action,
            String targetEntity,
            String targetKey,
            String oldValue,
            String newValue,
            String ipAddress,
            String reason) {

        AdminAuditLog logEntry = AdminAuditLog.builder()
                .actorUsername(actorUsername != null ? actorUsername : "SYSTEM")
                .actorRole(actorRole != null ? actorRole : "ADMIN")
                .action(action)
                .targetEntity(targetEntity)
                .targetKey(targetKey)
                .oldValue(oldValue)
                .newValue(newValue)
                .ipAddress(ipAddress != null ? ipAddress : "127.0.0.1")
                .reason(reason != null ? reason : "Không có ghi chú")
                .createdAt(LocalDateTime.now())
                .build();

        log.info("📝 AUDIT TRAIL: [{}] by [{}] on [{}:{}] - Reason: {}", 
                action, actorUsername, targetEntity, targetKey, reason);

        return auditLogRepository.save(logEntry);
    }

    /**
     * Tra cứu danh sách nhật ký kiểm toán với bộ lọc động và phân trang
     */
    @Transactional(readOnly = true)
    public Page<AdminAuditLogResponse> getAuditLogs(AuditLogFilterRequest filter) {
        int page = Math.max(0, filter.getPage());
        int size = filter.getSize() > 0 ? filter.getSize() : 20;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<AdminAuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(filter.getActorUsername())) {
                predicates.add(cb.equal(root.get("actorUsername"), filter.getActorUsername().trim()));
            }

            if (StringUtils.hasText(filter.getAction()) && !"ALL".equalsIgnoreCase(filter.getAction())) {
                predicates.add(cb.equal(root.get("action"), filter.getAction().trim()));
            }

            if (StringUtils.hasText(filter.getTargetEntity()) && !"ALL".equalsIgnoreCase(filter.getTargetEntity())) {
                predicates.add(cb.equal(root.get("targetEntity"), filter.getTargetEntity().trim()));
            }

            if (StringUtils.hasText(filter.getKeyword())) {
                String likePattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                Predicate keywordPredicate = cb.or(
                        cb.like(cb.lower(root.get("targetKey")), likePattern),
                        cb.like(cb.lower(root.get("reason")), likePattern),
                        cb.like(cb.lower(root.get("actorUsername")), likePattern)
                );
                predicates.add(keywordPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<AdminAuditLog> logPage = auditLogRepository.findAll(spec, pageable);

        return logPage.map(this::mapToResponse);
    }

    private AdminAuditLogResponse mapToResponse(AdminAuditLog entity) {
        return AdminAuditLogResponse.builder()
                .id(entity.getId())
                .actorUsername(entity.getActorUsername())
                .actorRole(entity.getActorRole())
                .action(entity.getAction())
                .targetEntity(entity.getTargetEntity())
                .targetKey(entity.getTargetKey())
                .oldValue(entity.getOldValue())
                .newValue(entity.getNewValue())
                .ipAddress(entity.getIpAddress())
                .reason(entity.getReason())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
