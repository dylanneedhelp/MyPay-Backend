package com.mypay.loan_service.repositories;

import com.mypay.loan_service.entities.RepaymentSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDate;
import java.util.List;

public interface RepaymentScheduleRepository extends JpaRepository<RepaymentSchedule,String> {
    List<RepaymentSchedule> findByStatusAndDueDateBefore(String status, LocalDate date);
    Page<RepaymentSchedule> findByLoanId(String loanId, Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE RepaymentSchedule r SET r.status = 'PAID', r.paidAt = CURRENT_TIMESTAMP WHERE r.id = :scheduleId AND r.status = 'PROCESSING'")
    int markAsPaidSafely(String scheduleId);
}
