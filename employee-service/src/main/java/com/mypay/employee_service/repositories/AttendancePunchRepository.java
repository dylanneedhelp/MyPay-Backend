package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.AttendancePunch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttendancePunchRepository extends JpaRepository<AttendancePunch, Long> {
    List<AttendancePunch> findByAttendanceRecordIdOrderByPunchTimeAsc(Long attendanceRecordId);
}
