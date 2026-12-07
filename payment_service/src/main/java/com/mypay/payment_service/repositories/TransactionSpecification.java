package com.mypay.payment_service.repositories;

import com.mypay.payment_service.dtos.request.TransactionFilterRequest;
import com.mypay.payment_service.entities.Transaction;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TransactionSpecification {

    public static Specification<Transaction> getSpecification(TransactionFilterRequest request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (request == null) {
                return cb.conjunction();
            }

            // 1. Keyword: transactionId, referenceId (Loan ID), customerWalletId
            if (request.getKeyword() != null && !request.getKeyword().trim().isEmpty()) {
                String kw = "%" + request.getKeyword().trim().toLowerCase() + "%";
                Predicate idMatch = cb.like(cb.lower(root.get("id")), kw);
                Predicate refMatch = cb.like(cb.lower(root.get("referenceId")), kw);
                Predicate walletMatch = cb.like(cb.lower(root.get("customerWalletId")), kw);
                Predicate msgMatch = cb.like(cb.lower(root.get("message")), kw);
                predicates.add(cb.or(idMatch, refMatch, walletMatch, msgMatch));
            }

            // 2. Transaction Type
            if (request.getTransactionType() != null && !request.getTransactionType().trim().isEmpty() 
                    && !"ALL".equalsIgnoreCase(request.getTransactionType().trim())) {
                predicates.add(cb.equal(root.get("transactionType"), request.getTransactionType().trim()));
            }

            // 3. Status
            if (request.getStatus() != null && !request.getStatus().trim().isEmpty()
                    && !"ALL".equalsIgnoreCase(request.getStatus().trim())) {
                predicates.add(cb.equal(root.get("status"), request.getStatus().trim().toUpperCase()));
            }

            // 4. Date Range: fromDate, toDate
            if (request.getFromDate() != null && !request.getFromDate().trim().isEmpty()) {
                LocalDateTime from = parseDateTime(request.getFromDate().trim(), true);
                if (from != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
                }
            }

            if (request.getToDate() != null && !request.getToDate().trim().isEmpty()) {
                LocalDateTime to = parseDateTime(request.getToDate().trim(), false);
                if (to != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static LocalDateTime parseDateTime(String dateStr, boolean isStartOfDay) {
        try {
            if (dateStr.length() == 10) { // yyyy-MM-dd
                LocalDate localDate = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
                return isStartOfDay ? localDate.atStartOfDay() : localDate.atTime(LocalTime.MAX);
            }
            return LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME);
        } catch (Exception e) {
            try {
                LocalDate localDate = LocalDate.parse(dateStr.substring(0, 10));
                return isStartOfDay ? localDate.atStartOfDay() : localDate.atTime(LocalTime.MAX);
            } catch (Exception ex) {
                return null;
            }
        }
    }
}
