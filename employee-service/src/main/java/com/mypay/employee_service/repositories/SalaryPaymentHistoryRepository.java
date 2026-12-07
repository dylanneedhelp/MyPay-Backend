package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.SalaryPaymentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// CODE MỚI THÊM: Repository cho SalaryPaymentHistory
@Repository
public interface SalaryPaymentHistoryRepository extends JpaRepository<SalaryPaymentHistory, Long> {
    List<SalaryPaymentHistory> findByAccountantId(String accountantId);
    java.util.Optional<SalaryPaymentHistory> findTopByPayrollIdOrderByIdDesc(Long payrollId);
}
