package com.mypay.employee_service.repositories;

import com.mypay.employee_service.entities.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findByEmployeeProfileId(String employeeProfileId);

    Optional<AttendanceRecord> findByEmployeeProfileIdAndAttendanceDate(String employeeProfileId, LocalDate attendanceDate);

    List<AttendanceRecord> findByEmployeeProfileIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            String employeeProfileId, LocalDate startDate, LocalDate endDate);

    List<AttendanceRecord> findByAttendanceDateBetweenOrderByAttendanceDateDesc(
            LocalDate startDate, LocalDate endDate);

    List<AttendanceRecord> findByAttendanceDate(LocalDate attendanceDate);

    @Query("SELECT a FROM AttendanceRecord a " +
            "WHERE a.employeeProfile.id = :employeeId " +
            "AND a.attendanceDate = :date ORDER BY a.id DESC LIMIT 1")
    Optional<AttendanceRecord> findLatestRecordForToday(@Param("employeeId") String employeeId, @Param("date") LocalDate date);

    @Query("SELECT COUNT(a) FROM AttendanceRecord a " +
            "WHERE a.employeeProfile.id = :employeeId " +
            "AND a.attendanceDate >= :startDate AND a.attendanceDate <= :endDate " +
            "AND a.status IN ('ON_TIME', 'LATE', 'EARLY_LEAVE', 'LATE_AND_EARLY')")
    long countWorkDays(@Param("employeeId") String employeeId,
                      @Param("startDate") LocalDate startDate,
                      @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(a) FROM AttendanceRecord a " +
            "WHERE a.employeeProfile.id = :employeeId " +
            "AND a.attendanceDate >= :startDate AND a.attendanceDate <= :endDate " +
            "AND a.status IN ('LATE', 'LATE_AND_EARLY')")
    long countLateDays(@Param("employeeId") String employeeId,
                      @Param("startDate") LocalDate startDate,
                      @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(a) FROM AttendanceRecord a " +
            "WHERE a.employeeProfile.id = :employeeId " +
            "AND a.attendanceDate >= :startDate AND a.attendanceDate <= :endDate " +
            "AND a.attendanceType IN ('ANNUAL_LEAVE', 'SICK_LEAVE', 'UNPAID_LEAVE')")
    long countLeaveDays(@Param("employeeId") String employeeId,
                       @Param("startDate") LocalDate startDate,
                       @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(a.workHours), 0.0) FROM AttendanceRecord a " +
            "WHERE a.employeeProfile.id = :employeeId " +
            "AND a.attendanceDate >= :startDate AND a.attendanceDate <= :endDate")
    Double sumWorkHours(@Param("employeeId") String employeeId,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate);
}
