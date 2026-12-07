package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.EmployeeProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// CODE MỚI THÊM: Repository cho EmployeeProfile
@Repository
public interface EmployeeProfileRepository extends JpaRepository<EmployeeProfile, String> {
}
