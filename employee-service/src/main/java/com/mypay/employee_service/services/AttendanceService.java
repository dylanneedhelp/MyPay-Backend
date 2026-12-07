package com.mypay.employee_service.services;

import com.mypay.employee_service.Exception.AppException;
import com.mypay.employee_service.Exception.ErrorCode;
import com.mypay.employee_service.dtos.request.AttendanceCheckInRequest;
import com.mypay.employee_service.dtos.request.AttendanceCheckOutRequest;
import com.mypay.employee_service.dtos.request.AttendanceLeaveRequest;
import com.mypay.employee_service.dtos.request.ScanQrRequest;
import com.mypay.employee_service.dtos.response.AttendancePunchDto;
import com.mypay.employee_service.dtos.response.AttendanceRecordResponse;
import com.mypay.employee_service.dtos.response.AttendanceSummaryResponse;
import com.mypay.employee_service.dtos.response.AttendanceTodayResponse;
import com.mypay.employee_service.dtos.response.DailyQrResponse;
import com.mypay.employee_service.entities.AttendancePunch;
import com.mypay.employee_service.entities.AttendanceRecord;
import com.mypay.employee_service.entities.EmployeeProfile;
import com.mypay.employee_service.repositories.AttendancePunchRepository;
import com.mypay.employee_service.repositories.AttendanceRecordRepository;
import com.mypay.employee_service.repositories.EmployeeProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private final AttendanceRecordRepository attendanceRepository;
    private final AttendancePunchRepository punchRepository;
    private final EmployeeProfileRepository employeeRepository;
    private final Optional<StringRedisTemplate> redisTemplate;

    // Fallback in-memory map for QR tokens with expiration if Redis is not running
    private static final Map<String, Long> IN_MEMORY_QR_STORE = new ConcurrentHashMap<>();

    private static final LocalTime STANDARD_START_TIME = LocalTime.of(8, 30);
    private static final LocalTime STANDARD_END_TIME = LocalTime.of(17, 30);
    private static final int QR_EXPIRY_SECONDS = 60; // Mã QR tự làm mới sau 60 giây

    // ==========================================
    // 1. DYNAMIC ROLLING SINGLE-USE QR CODE
    // ==========================================

    /**
     * Sinh mã QR động cho trạm Kiosk văn phòng.
     * Mã tự động hết hạn sau 60 giây HOẶC bị hủy ngay lập tức sau khi 1 nhân viên quét thành công (chống gian lận).
     */
    public DailyQrResponse generateRollingQrToken() {
        String uniqueId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        LocalDate today = LocalDate.now();
        String qrToken = "MYPAY:ATTENDANCE:" + today + ":" + uniqueId;

        // Lưu vào Redis (TTL 60s) hoặc fallback in-memory
        try {
            if (redisTemplate.isPresent()) {
                redisTemplate.get().opsForValue().set("ATTENDANCE_QR:" + qrToken, "ACTIVE", QR_EXPIRY_SECONDS, TimeUnit.SECONDS);
            } else {
                IN_MEMORY_QR_STORE.put(qrToken, System.currentTimeMillis() + (QR_EXPIRY_SECONDS * 1000L));
            }
        } catch (Exception e) {
            log.warn("Redis unavailable, using in-memory QR token store: {}", e.getMessage());
            IN_MEMORY_QR_STORE.put(qrToken, System.currentTimeMillis() + (QR_EXPIRY_SECONDS * 1000L));
        }

        return DailyQrResponse.builder()
                .qrToken(qrToken)
                .expiresInSeconds(QR_EXPIRY_SECONDS)
                .date(today)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Nhân viên quét mã QR từ thiết bị cá nhân.
     * Token được thu hồi ngay lập tức (Single-use) để ngăn nhân viên chụp ảnh gửi cho đồng nghiệp ở nhà!
     */
    @Transactional
    public AttendanceRecordResponse scanDynamicQr(String employeeId, ScanQrRequest request) {
        String token = request.getQrToken();
        if (token == null || !token.startsWith("MYPAY:ATTENDANCE:")) {
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }

        // Kiểm tra tính hợp lệ của token
        boolean isValid = false;
        try {
            if (redisTemplate.isPresent()) {
                String val = redisTemplate.get().opsForValue().get("ATTENDANCE_QR:" + token);
                if ("ACTIVE".equals(val)) {
                    isValid = true;
                    // HỦY TOKEN NGAY LẬP TỨC ĐỂ KHÔNG THỂ TÁI SỬ DỤNG
                    redisTemplate.get().delete("ATTENDANCE_QR:" + token);
                }
            } else {
                Long expireAt = IN_MEMORY_QR_STORE.remove(token);
                if (expireAt != null && expireAt > System.currentTimeMillis()) {
                    isValid = true;
                }
            }
        } catch (Exception e) {
            Long expireAt = IN_MEMORY_QR_STORE.remove(token);
            if (expireAt != null && expireAt > System.currentTimeMillis()) {
                isValid = true;
            }
        }

        if (!isValid) {
            throw new RuntimeException("Mã QR đã hết hạn hoặc đã được sử dụng trước đó! Vui lòng quét mã QR mới đang hiển thị trên màn hình văn phòng.");
        }

        // Tiến hành ghi nhận lượt quét In/Out (Multi-session)
        return recordPunch(employeeId, "QR_ROTATING", request.getNote());
    }

    // ==========================================
    // 2. MULTI-SESSION PUNCH IN / OUT LOGIC
    // ==========================================

    @Transactional
    public AttendanceRecordResponse checkIn(String employeeId, AttendanceCheckInRequest request) {
        String note = request != null ? request.getNote() : null;
        return recordPunch(employeeId, "MANUAL_BUTTON", note, "IN");
    }

    @Transactional
    public AttendanceRecordResponse checkOut(String employeeId, AttendanceCheckOutRequest request) {
        String note = request != null ? request.getNote() : null;
        return recordPunch(employeeId, "MANUAL_BUTTON", note, "OUT");
    }

    @Transactional
    public AttendanceRecordResponse recordPunch(String employeeId, String method, String note) {
        return recordPunch(employeeId, method, note, null);
    }

    @Transactional
    public AttendanceRecordResponse recordPunch(String employeeId, String method, String note, String forcedType) {
        EmployeeProfile employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        AttendanceRecord record = attendanceRepository.findByEmployeeProfileIdAndAttendanceDate(employeeId, today)
                .orElseGet(() -> attendanceRepository.save(AttendanceRecord.builder()
                        .employeeProfile(employee)
                        .attendanceDate(today)
                        .attendanceType("WORK")
                        .status("ON_TIME")
                        .workHours(0.0)
                        .lateMinutes(0)
                        .earlyLeaveMinutes(0)
                        .build()));

        // Lấy danh sách các punch hôm nay
        List<AttendancePunch> punches = punchRepository.findByAttendanceRecordIdOrderByPunchTimeAsc(record.getId());

        // Xác định loại punch: nếu không ép buộc (forcedType) thì tự động đảo trạng thái (IN -> OUT -> IN -> OUT)
        String punchType;
        if (forcedType != null) {
            punchType = forcedType;
        } else if (punches.isEmpty() || "OUT".equals(punches.get(punches.size() - 1).getPunchType())) {
            punchType = "IN";
        } else {
            punchType = "OUT";
        }

        // Tạo punch mới
        AttendancePunch newPunch = AttendancePunch.builder()
                .attendanceRecord(record)
                .punchType(punchType)
                .punchTime(now)
                .punchMethod(method != null ? method : "QR_ROTATING")
                .note(note)
                .build();
        punchRepository.save(newPunch);
        punches.add(newPunch);

        // Cập nhật mốc giờ đầu tiên và mốc giờ cuối cùng
        if ("IN".equals(punchType)) {
            if (record.getCheckInTime() == null) {
                record.setCheckInTime(now);
                LocalTime checkInTime = now.toLocalTime();
                int lateMins = 0;
                if (checkInTime.isAfter(STANDARD_START_TIME)) {
                    lateMins = (int) Duration.between(STANDARD_START_TIME, checkInTime).toMinutes();
                }
                record.setLateMinutes(lateMins);
            }
        } else { // OUT
            record.setCheckOutTime(now);
            LocalTime checkOutTime = now.toLocalTime();
            int earlyMins = 0;
            if (checkOutTime.isBefore(STANDARD_END_TIME)) {
                earlyMins = (int) Duration.between(checkOutTime, STANDARD_END_TIME).toMinutes();
            }
            record.setEarlyLeaveMinutes(earlyMins);
        }

        // TÍNH TOÁN CỘNG DỒN TỔNG GIỜ LÀM THỰC TẾ (CỘNG CÁC PHIÊN IN -> OUT)
        double totalWorkHours = calculateTotalWorkHoursFromPunches(punches);
        record.setWorkHours(totalWorkHours);

        // Xác định trạng thái cuối
        boolean isLate = record.getLateMinutes() != null && record.getLateMinutes() > 0;
        boolean isEarly = record.getEarlyLeaveMinutes() != null && record.getEarlyLeaveMinutes() > 0;
        if (isLate && isEarly) {
            record.setStatus("LATE_AND_EARLY");
        } else if (isLate) {
            record.setStatus("LATE");
        } else if (isEarly && record.getCheckOutTime() != null) {
            record.setStatus("EARLY_LEAVE");
        } else {
            record.setStatus("ON_TIME");
        }

        record = attendanceRepository.save(record);
        log.info("Ghi nhận lượt punch {} cho nhân viên {} qua {}, tổng giờ làm: {}h",
                punchType, employeeId, method, totalWorkHours);

        return mapToResponse(record, punches);
    }

    /**
     * Thuật toán ghép cặp IN -> OUT để tính tổng giờ làm việc thực tế, loại trừ thời gian ra ngoài.
     */
    private double calculateTotalWorkHoursFromPunches(List<AttendancePunch> punches) {
        if (punches == null || punches.isEmpty()) return 0.0;

        long totalWorkedMinutes = 0;
        AttendancePunch currentIn = null;

        for (AttendancePunch p : punches) {
            if ("IN".equals(p.getPunchType())) {
                currentIn = p;
            } else if ("OUT".equals(p.getPunchType()) && currentIn != null) {
                long durationMinutes = Duration.between(currentIn.getPunchTime(), p.getPunchTime()).toMinutes();
                if (durationMinutes > 0) {
                    // Nếu phiên kéo dài xuyên suốt cả khung giờ nghỉ trưa (12:00 - 13:00), trừ 60 phút nghỉ trưa
                    LocalTime inTime = currentIn.getPunchTime().toLocalTime();
                    LocalTime outTime = p.getPunchTime().toLocalTime();
                    if (inTime.isBefore(LocalTime.of(12, 0)) && outTime.isAfter(LocalTime.of(13, 0))) {
                        durationMinutes = Math.max(0, durationMinutes - 60);
                    }
                    totalWorkedMinutes += durationMinutes;
                }
                currentIn = null;
            }
        }

        // Làm tròn 1 chữ số thập phân (ví dụ 7.5h)
        double hours = Math.round((totalWorkedMinutes / 60.0) * 10.0) / 10.0;
        return Math.min(hours, 12.0); // Tối đa 12 tiếng/ngày
    }

    @Transactional
    public String scanToggle(String employeeId) {
        AttendanceRecordResponse res = recordPunch(employeeId, "MANUAL_BUTTON", null);
        return res.getCheckOutTime() != null ? "CHECK_OUT_SUCCESS" : "CHECK_IN_SUCCESS";
    }

    @Transactional
    public void submitLeave(String employeeId, AttendanceLeaveRequest request) {
        EmployeeProfile employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        LocalDate cur = request.getFromDate();
        LocalDate end = request.getToDate();

        while (!cur.isAfter(end)) {
            if (cur.getDayOfWeek() != DayOfWeek.SATURDAY && cur.getDayOfWeek() != DayOfWeek.SUNDAY) {
                final LocalDate checkDate = cur;
                AttendanceRecord record = attendanceRepository.findByEmployeeProfileIdAndAttendanceDate(employeeId, checkDate)
                        .orElseGet(() -> AttendanceRecord.builder()
                                .employeeProfile(employee)
                                .attendanceDate(checkDate)
                                .build());

                record.setAttendanceType(request.getLeaveType());
                record.setStatus("ON_LEAVE");
                record.setWorkHours("ANNUAL_LEAVE".equals(request.getLeaveType()) ? 8.0 : 0.0);
                record.setNote(request.getReason());

                attendanceRepository.save(record);
            }
            cur = cur.plusDays(1);
        }
    }

    public AttendanceTodayResponse getTodayAttendance(String employeeId) {
        EmployeeProfile employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        LocalDate today = LocalDate.now();
        Optional<AttendanceRecord> opt = attendanceRepository.findByEmployeeProfileIdAndAttendanceDate(employeeId, today);

        if (opt.isEmpty()) {
            return AttendanceTodayResponse.builder()
                    .employeeId(employeeId)
                    .employeeName(employee.getFullName())
                    .date(today)
                    .status("NOT_CHECKED_IN")
                    .canCheckIn(true)
                    .canCheckOut(false)
                    .build();
        }

        AttendanceRecord record = opt.get();
        List<AttendancePunch> punches = punchRepository.findByAttendanceRecordIdOrderByPunchTimeAsc(record.getId());
        boolean isCurrentlyIn = !punches.isEmpty() && "IN".equals(punches.get(punches.size() - 1).getPunchType());

        return AttendanceTodayResponse.builder()
                .employeeId(employeeId)
                .employeeName(employee.getFullName())
                .date(today)
                .checkInTime(record.getCheckInTime())
                .checkOutTime(record.getCheckOutTime())
                .status(record.getStatus())
                .workHours(record.getWorkHours())
                .canCheckIn(!isCurrentlyIn)
                .canCheckOut(isCurrentlyIn)
                .build();
    }

    public List<AttendanceRecordResponse> getMonthlyHistory(String employeeId, int month, int year) {
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        return attendanceRepository.findByEmployeeProfileIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(employeeId, start, end)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<AttendanceSummaryResponse> getMonthlySummary(int month, int year, String department) {
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        List<EmployeeProfile> employees = employeeRepository.findAll().stream()
                .filter(e -> e.getRole() != null && !e.getRole().toUpperCase().contains("ADMIN"))
                .collect(Collectors.toList());

        if (department != null && !department.isBlank() && !"ALL".equalsIgnoreCase(department)) {
            employees = employees.stream()
                    .filter(e -> department.equalsIgnoreCase(e.getDepartment()))
                    .collect(Collectors.toList());
        }

        List<AttendanceSummaryResponse> list = new ArrayList<>();
        for (EmployeeProfile emp : employees) {
            long workDays = attendanceRepository.countWorkDays(emp.getId(), start, end);
            long lateDays = attendanceRepository.countLateDays(emp.getId(), start, end);
            long leaveDays = attendanceRepository.countLeaveDays(emp.getId(), start, end);
            Double totalHours = attendanceRepository.sumWorkHours(emp.getId(), start, end);

            double complianceRate = 100.0;
            if (workDays > 0) {
                complianceRate = Math.max(0.0, Math.round(((double) (workDays - lateDays) / workDays * 100.0) * 10.0) / 10.0);
            }

            list.add(AttendanceSummaryResponse.builder()
                    .employeeId(emp.getId())
                    .employeeName(emp.getFullName())
                    .avatar(emp.getAvatar())
                    .department(emp.getDepartment())
                    .role(emp.getRole())
                    .month(month)
                    .year(year)
                    .totalWorkDays(workDays)
                    .totalWorkHours(totalHours != null ? Math.round(totalHours * 10.0) / 10.0 : 0.0)
                    .totalLateDays(lateDays)
                    .totalLeaveDays(leaveDays)
                    .complianceRate(complianceRate)
                    .build());
        }

        return list;
    }

    public AttendanceSummaryResponse getMySummary(String employeeId, int month, int year) {
        EmployeeProfile emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        long workDays = attendanceRepository.countWorkDays(emp.getId(), start, end);
        long lateDays = attendanceRepository.countLateDays(emp.getId(), start, end);
        long leaveDays = attendanceRepository.countLeaveDays(emp.getId(), start, end);
        Double totalHours = attendanceRepository.sumWorkHours(emp.getId(), start, end);

        double complianceRate = 100.0;
        if (workDays > 0) {
            complianceRate = Math.max(0.0, Math.round(((double) (workDays - lateDays) / workDays * 100.0) * 10.0) / 10.0);
        }

        return AttendanceSummaryResponse.builder()
                .employeeId(emp.getId())
                .employeeName(emp.getFullName())
                .avatar(emp.getAvatar())
                .department(emp.getDepartment())
                .role(emp.getRole())
                .month(month)
                .year(year)
                .totalWorkDays(workDays)
                .totalWorkHours(totalHours != null ? Math.round(totalHours * 10.0) / 10.0 : 0.0)
                .totalLateDays(lateDays)
                .totalLeaveDays(leaveDays)
                .complianceRate(complianceRate)
                .build();
    }

    public List<AttendanceRecordResponse> getDetailedLogs(int month, int year, String department, String employeeId) {
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        List<AttendanceRecord> records;
        if (employeeId != null && !employeeId.isBlank()) {
            records = attendanceRepository.findByEmployeeProfileIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(employeeId, start, end);
        } else {
            records = attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateDesc(start, end);
            if (department != null && !department.isBlank() && !"ALL".equalsIgnoreCase(department)) {
                records = records.stream()
                        .filter(r -> department.equalsIgnoreCase(r.getEmployeeProfile().getDepartment()))
                        .collect(Collectors.toList());
            }
        }

        // Loại bỏ admin khỏi logs
        records = records.stream()
                .filter(r -> r.getEmployeeProfile().getRole() != null && !r.getEmployeeProfile().getRole().toUpperCase().contains("ADMIN"))
                .collect(Collectors.toList());

        return records.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    // ==========================================
    // 3. SEED TEST DATA FOR CURRENT MONTH
    // ==========================================

    @Transactional
    public int seedAttendanceData(int month, int year) {
        List<EmployeeProfile> employees = employeeRepository.findAll().stream()
                .filter(e -> e.getRole() != null && !e.getRole().toUpperCase().contains("ADMIN"))
                .collect(Collectors.toList());

        YearMonth ym = YearMonth.of(year, month);
        LocalDate today = LocalDate.now();
        LocalDate lastDay = ym.atEndOfMonth();
        if (lastDay.isAfter(today)) {
            lastDay = today;
        }

        int totalSeededRecords = 0;
        Random random = new Random(42);

        for (EmployeeProfile emp : employees) {
            LocalDate cur = ym.atDay(1);
            while (!cur.isAfter(lastDay)) {
                if (cur.getDayOfWeek() != DayOfWeek.SATURDAY && cur.getDayOfWeek() != DayOfWeek.SUNDAY) {
                    final LocalDate date = cur;
                    Optional<AttendanceRecord> existing = attendanceRepository.findByEmployeeProfileIdAndAttendanceDate(emp.getId(), date);
                    if (existing.isEmpty()) {
                        int randType = random.nextInt(100);
                        AttendanceRecord record;

                        if (randType < 80) { // 80% đúng giờ
                            int inMin = 15 + random.nextInt(14); // 08:15 - 08:29
                            LocalDateTime in = date.atTime(8, inMin);
                            LocalDateTime out = date.atTime(17, 30 + random.nextInt(15));
                            record = AttendanceRecord.builder()
                                    .employeeProfile(emp)
                                    .attendanceDate(date)
                                    .checkInTime(in)
                                    .checkOutTime(out)
                                    .workHours(8.0)
                                    .lateMinutes(0)
                                    .earlyLeaveMinutes(0)
                                    .attendanceType("WORK")
                                    .status("ON_TIME")
                                    .build();
                            record = attendanceRepository.save(record);
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("IN").punchTime(in).punchMethod("QR_ROTATING").build());
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("OUT").punchTime(out).punchMethod("QR_ROTATING").build());
                        } else if (randType < 92) { // 12% đi muộn 10-25 phút
                            int lateMins = 10 + random.nextInt(16);
                            LocalDateTime in = date.atTime(8, 30).plusMinutes(lateMins);
                            LocalDateTime out = date.atTime(17, 35);
                            record = AttendanceRecord.builder()
                                    .employeeProfile(emp)
                                    .attendanceDate(date)
                                    .checkInTime(in)
                                    .checkOutTime(out)
                                    .workHours(7.8)
                                    .lateMinutes(lateMins)
                                    .earlyLeaveMinutes(0)
                                    .attendanceType("WORK")
                                    .status("LATE")
                                    .note("Kẹt xe giờ cao điểm")
                                    .build();
                            record = attendanceRepository.save(record);
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("IN").punchTime(in).punchMethod("QR_ROTATING").build());
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("OUT").punchTime(out).punchMethod("QR_ROTATING").build());
                        } else { // 8% Ra ngoài giữa giờ (Multi-session: In 08:25 -> Out 11:30 | In 13:30 -> Out 17:30)
                            LocalDateTime in1 = date.atTime(8, 25);
                            LocalDateTime out1 = date.atTime(11, 30);
                            LocalDateTime in2 = date.atTime(13, 30);
                            LocalDateTime out2 = date.atTime(17, 30);
                            record = AttendanceRecord.builder()
                                    .employeeProfile(emp)
                                    .attendanceDate(date)
                                    .checkInTime(in1)
                                    .checkOutTime(out2)
                                    .workHours(7.1)
                                    .lateMinutes(0)
                                    .earlyLeaveMinutes(0)
                                    .attendanceType("WORK")
                                    .status("ON_TIME")
                                    .note("Ra ngoài công tác phiên trưa (11:30 - 13:30)")
                                    .build();
                            record = attendanceRepository.save(record);
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("IN").punchTime(in1).punchMethod("QR_ROTATING").build());
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("OUT").punchTime(out1).punchMethod("QR_ROTATING").note("Ra ngoài gặp khách").build());
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("IN").punchTime(in2).punchMethod("QR_ROTATING").note("Quay lại văn phòng").build());
                            punchRepository.save(AttendancePunch.builder().attendanceRecord(record).punchType("OUT").punchTime(out2).punchMethod("QR_ROTATING").build());
                        }
                        totalSeededRecords++;
                    }
                }
                cur = cur.plusDays(1);
            }
        }

        log.info("Đã seed thành công {} bản ghi chấm công thực tế cho tháng {}/{}", totalSeededRecords, month, year);
        return totalSeededRecords;
    }

    private AttendanceRecordResponse mapToResponse(AttendanceRecord record) {
        List<AttendancePunch> punches = punchRepository.findByAttendanceRecordIdOrderByPunchTimeAsc(record.getId());
        return mapToResponse(record, punches);
    }

    private AttendanceRecordResponse mapToResponse(AttendanceRecord record, List<AttendancePunch> punches) {
        List<AttendancePunchDto> punchDtos = punches != null ? punches.stream()
                .map(p -> AttendancePunchDto.builder()
                        .id(p.getId())
                        .punchType(p.getPunchType())
                        .punchTime(p.getPunchTime())
                        .punchMethod(p.getPunchMethod())
                        .note(p.getNote())
                        .build())
                .collect(Collectors.toList()) : Collections.emptyList();

        return AttendanceRecordResponse.builder()
                .id(record.getId())
                .employeeId(record.getEmployeeProfile().getId())
                .employeeName(record.getEmployeeProfile().getFullName())
                .department(record.getEmployeeProfile().getDepartment())
                .attendanceDate(record.getAttendanceDate())
                .checkInTime(record.getCheckInTime())
                .checkOutTime(record.getCheckOutTime())
                .workHours(record.getWorkHours())
                .lateMinutes(record.getLateMinutes())
                .earlyLeaveMinutes(record.getEarlyLeaveMinutes())
                .attendanceType(record.getAttendanceType())
                .status(record.getStatus())
                .note(record.getNote())
                .punches(punchDtos)
                .build();
    }
}
