package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    List<Payroll> findByEmployeeProfileId(String employeeProfileId);

    @Query("SELECT p FROM Payroll p LEFT JOIN FETCH p.employeeProfile WHERE p.month = :month AND p.year = :year")
    List<Payroll> findByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    List<Payroll> findByEmployeeProfileIdOrderByYearDescMonthDesc(String employeeProfileId);

    Optional<Payroll> findByEmployeeProfileIdAndMonthAndYear(String employeeProfileId, Integer month, Integer year);

    @Query("SELECT COALESCE(SUM(p.netSalary), 0) FROM Payroll p WHERE p.month = :month AND p.year = :year")
    BigDecimal sumNetSalaryByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    @Query("SELECT COALESCE(SUM(p.kpiBonusAmount), 0) FROM Payroll p WHERE p.month = :month AND p.year = :year")
    BigDecimal sumKpiBonusByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    @Query("SELECT COALESCE(SUM(p.grossSalary), 0) FROM Payroll p WHERE p.month = :month AND p.year = :year")
    BigDecimal sumGrossSalaryByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    @Query("SELECT COUNT(p) FROM Payroll p WHERE p.month = :month AND p.year = :year AND p.paymentStatus = 'PENDING_APPROVAL'")
    long countPendingApprovalByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    @Query("SELECT COUNT(p) FROM Payroll p WHERE p.month = :month AND p.year = :year AND p.paymentStatus = 'PAID'")
    long countPaidByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);

    @Query("SELECT COUNT(p) FROM Payroll p WHERE p.month = :month AND p.year = :year")
    long countTotalByMonthAndYear(@Param("month") Integer month, @Param("year") Integer year);
}
