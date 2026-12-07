package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.SalaryContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalaryContractRepository extends JpaRepository<SalaryContract, Long> {

    Optional<SalaryContract> findByEmployeeProfileIdAndStatus(String employeeProfileId, String status);

    Optional<SalaryContract> findFirstByEmployeeProfileIdOrderByEffectiveFromDesc(String employeeProfileId);

    List<SalaryContract> findByEmployeeProfileId(String employeeProfileId);
}
