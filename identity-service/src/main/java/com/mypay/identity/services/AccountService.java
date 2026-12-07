package com.mypay.identity.services;

import com.mypay.identity.Exception.AppException;
import com.mypay.identity.Exception.ErrorCode;
import com.mypay.identity.dtos.Request.*;
import com.mypay.identity.dtos.UserStatsDTO;
import com.mypay.identity.dtos.Response.TokenResponse;
import com.mypay.identity.dtos.Response.UserResponse;
import com.mypay.identity.dtos.message.NotificationMessage;
import com.mypay.identity.entities.*;
import com.mypay.identity.enums.AccountStatus;
import com.mypay.identity.repositories.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.ParseException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AccountService {
    private final UserRepository _userRepository;
    private final RoleRepository _roleRepository;
    private final RefreshTokenRepository _refreshTokenRepository;
    private final LoginLogRepository _loginLogRepository;
    private final StringRedisTemplate _redisTemplate;
    private final JavaMailSender _mailSender;
    private final InvalidatedTokenRepository _invalidatedTokenRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final RabbitTemplate _rabbitTemplate;
    @Value("${jwt.signKey}")
    private String SIGNER_KEY;

    @Value("${jwt.valid-duration}")
    private long VALID_DURATION;

    public AccountService(UserRepository userRepository, RoleRepository roleRepository,
                          RefreshTokenRepository refreshTokenRepository, LoginLogRepository loginLogRepository,
                          InvalidatedTokenRepository invalidatedTokenRepository,StringRedisTemplate redisTemplate,
                          JavaMailSender mailSender, RabbitTemplate rabbitTemplate) {
        _userRepository = userRepository;
        _roleRepository = roleRepository;
        _refreshTokenRepository = refreshTokenRepository;
        _loginLogRepository = loginLogRepository;
        _redisTemplate = redisTemplate;
        _invalidatedTokenRepository = invalidatedTokenRepository;
        _mailSender = mailSender;
        _rabbitTemplate = rabbitTemplate;
    }
    public String register (UserRegisterRequest request){
        if(_userRepository.existsByUsername(request.getUsername())){
            throw new AppException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        var userRole = _roleRepository.findById("USER")
                .orElseThrow(() -> new AppException(ErrorCode.DEFAULT_ROLE_NOT_FOUND));

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        var user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .isActive(false)
                .email(request.getEmail())
                .status(AccountStatus.PENDING)
                .roles(roles)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        user = _userRepository.save(user);

        UserStatsDTO userStats = UserStatsDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .registrationDate(user.getCreatedAt())
                .role("USER")
                .build();
        _rabbitTemplate.convertAndSend("mypay_direct_exchange", "user.stats.routing", userStats);

        String otpCode = String.format("%06d", new Random().nextInt(999999));
        String redisKey = "OTP:" + request.getEmail();
        _redisTemplate.opsForValue().set(redisKey, otpCode, 3, TimeUnit.MINUTES);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(request.getEmail());
            message.setSubject("Mã xác thực tài khoản MyPay");
            message.setText("Chào " + request.getFullName() + ",\nMã OTP kích hoạt ví MyPay của bạn là: " + otpCode + "\nMã này có hiệu lực trong vòng 3 phút.");
            _mailSender.send(message);
        } catch (Exception e) {
            System.out.println("Lỗi gửi email: " + e.getMessage() + ". Nhớ kiểm tra lại cấu hình tài khoản SMTP Gmail!");
        }
        return "create account success";
    }

    // CODE MỚI THÊM: Tạo tài khoản dành riêng cho Nhân viên/Admin nội bộ (có truyền Role)
    public String registerEmployee(EmployeeRegisterRequest request) {
        if(_userRepository.existsByUsername(request.getUsername())){
            throw new AppException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }

        // Tìm Role được truyền vào (VD: ACCOUNTANT, APPRAISER, APPROVER, ADMIN)
        var employeeRole = _roleRepository.findById(request.getRole().toUpperCase())
                .orElseThrow(() -> new AppException(ErrorCode.DEFAULT_ROLE_NOT_FOUND));

        Set<Role> roles = new HashSet<>();
        roles.add(employeeRole);

        var user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .isActive(true) // Nhân viên nội bộ có thể kích hoạt sẵn hoặc theo luồng riêng
                .email(request.getEmail())
                .status(AccountStatus.ACTIVE) // Kích hoạt luôn
                .roles(roles)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        user = _userRepository.save(user);

        UserStatsDTO userStats = UserStatsDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .registrationDate(user.getCreatedAt())
                .role(request.getRole().toUpperCase())
                .build();
        _rabbitTemplate.convertAndSend("mypay_direct_exchange", "user.stats.routing", userStats);

        return user.getId(); // Trả về ID để employee-service có thể lấy và lưu vào EmployeeProfile
    }

    public String verifyOtp(VerifyOtpRequest request) {
        String redisKey = "OTP:" + request.getEmail();

        String savedOtp = _redisTemplate.opsForValue().get(redisKey);

        if (savedOtp == null) {
            throw new AppException(ErrorCode.OTP_EXPIRED_OR_NOT_FOUND);
        }

        if (!savedOtp.equals(request.getOtpCode())) {
            throw new AppException(ErrorCode.OTP_INVALID);
        }


        User user = _userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.EMAIL_NOT_FOUND));

        user.setStatus(AccountStatus.ACTIVE);
        user.setActive(true);
        user.setUpdatedAt(LocalDateTime.now());
        _userRepository.save(user);
        _redisTemplate.delete(redisKey);
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(user.getId())
                .title("Kích hoạt ví thành công")
                .message("Chào mừng bạn đến với MyPay! Hãy hoàn tất định danh eKYC để sử dụng các dịch vụ tài chính.")
                .build();
        _rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);
        return "Verify success, you can login now!";
    }

    public String resendOtp(ResendOtpRequest request){
        var user =  _userRepository.findByEmail(request.getEmail()).orElseThrow(()-> new AppException(ErrorCode.EMAIL_NOT_FOUND));
        if(user.getStatus() == AccountStatus.ACTIVE && user.isActive() == true){
            throw new AppException(ErrorCode.ACCOUNT_ACTIVED);
        }
        String otpCode = String.format("%06d", new Random().nextInt(999999));
        String redisKey = "OTP:" + request.getEmail();
        _redisTemplate.opsForValue().set(redisKey, otpCode, 3, TimeUnit.MINUTES);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(request.getEmail());
            message.setSubject("Gửi lại mã xác thực MyPay");
            message.setText("Mã OTP mới của bạn là: " + otpCode + ". Mã có hiệu lực trong 3 phút.");
            _mailSender.send(message);
        } catch (Exception e) {
            throw new AppException(ErrorCode.ERROR_SEND_EMAIL);
        }
        return "Đã gửi lại mã OTP. Vui lòng kiểm tra email!";
    }
    public TokenResponse login(LoginRequest request, String ipAddress, String deviceInfo) {
        User user = _userRepository.findByUsername(request.getUsername()).orElse(null);


        if (user == null) {
            saveLoginLog(request.getUsername(), ipAddress, deviceInfo, false, "Tài khoản không tồn tại");
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        // Kiểm tra tài khoản bị khóa (Bao gồm do Admin khóa hoặc do nhập sai quá số lần)
        if (user.getStatus() == AccountStatus.LOCKED || user.isLocked()) {
            if (user.getLockoutEnd() != null && LocalDateTime.now().isAfter(user.getLockoutEnd()) && user.getStatus() != AccountStatus.LOCKED) {
                // Hết hạn khóa tạm thời 15 phút
                user.setLocked(false);
                user.setLockoutEnd(null);
                user.setFailedLoginAttempts(0);
                _userRepository.save(user);
            } else if (user.getStatus() == AccountStatus.LOCKED || (user.isLocked() && user.getLockoutEnd() == null)) {
                // Bị khóa bởi Quản trị viên (CIC / Rủi ro tín dụng)
                saveLoginLog(user.getUsername(), ipAddress, deviceInfo, false, "Tài khoản bị khóa bởi Quản trị viên");
                throw new AppException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản của bạn đang bị khóa bởi Quản trị viên (hoặc do rủi ro tín dụng/nợ xấu CIC). Vui lòng gửi khiếu nại mở khóa để được hỗ trợ.");
            } else {
                // Tạm khóa do nhập sai mật khẩu quá 5 lần
                saveLoginLog(user.getUsername(), ipAddress, deviceInfo, false, "Tài khoản tạm khóa do nhập sai mật khẩu");
                throw new AppException(ErrorCode.ACCOUNT_TEMPORARY_LOCKED);
            }
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
            if (user.getFailedLoginAttempts() >= 5) {
                user.setLocked(true);
                user.setLockoutEnd(LocalDateTime.now().plusMinutes(15));
            }
            _userRepository.save(user);
            saveLoginLog(user.getUsername(), ipAddress, deviceInfo, false, "Sai mật khẩu");
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }


        if (user.getStatus() == AccountStatus.PENDING) {
            saveLoginLog(user.getUsername(), ipAddress, deviceInfo, false, "Chưa xác thực OTP");
            throw new AppException(ErrorCode.ACCOUNT_NOT_VERIFIED);
        }
        if (user.getStatus() == AccountStatus.BANNED) {
            saveLoginLog(user.getUsername(), ipAddress, deviceInfo, false, "Tài khoản bị cấm");
            throw new AppException(ErrorCode.ACCOUNT_BANNED);
        }


        user.setFailedLoginAttempts(0);
        user.setLocked(false);
        user.setLockoutEnd(null);
        _userRepository.save(user);


        String accessToken = generateToken(user);
        String refreshTokenString = UUID.randomUUID().toString();

        RefreshToken refreshToken = RefreshToken.builder()
                .token(refreshTokenString)
                .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
                .user(user)
                .revoked(false)
                .build();
        _refreshTokenRepository.save(refreshToken);

        saveLoginLog(user.getUsername(), ipAddress, deviceInfo, true, "Thành công");
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(user.getId())
                .title("Đăng nhập mới")
                .message("Tài khoản của bạn vừa đăng nhập thành công. Thiết bị: " + deviceInfo)
                .build();
        _rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);
        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenString)
                .build();
    }
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = _refreshTokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (refreshToken.isRevoked() || refreshToken.getExpiryDate().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.REFRESH_TOKEN_EXPIRED);
        }


        _refreshTokenRepository.delete(refreshToken);

        String newAccessToken = generateToken(refreshToken.getUser());
        String newRefreshTokenString = UUID.randomUUID().toString();

        RefreshToken newRefreshToken = RefreshToken.builder()
                .token(newRefreshTokenString)
                .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
                .user(refreshToken.getUser())
                .revoked(false)
                .build();
        _refreshTokenRepository.save(newRefreshToken);

        return TokenResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshTokenString)
                .build();
    }


    public String changePassword(ChangePasswordRequest request) {
        User user = _userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new AppException(ErrorCode.OLD_PASSWORD_INCORRECT);
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        _userRepository.save(user);

        return "Đổi mật khẩu thành công!";
    }

    private String generateToken(User user) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);

        String roles = user.getRoles().stream()
                .map(Role::getRoleId)
                .collect(Collectors.joining(" "));

        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername())
                .issuer("mypay.com")
                .issueTime(new Date())
                .expirationTime(new Date(Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli()))
                .jwtID(UUID.randomUUID().toString())
                .claim("roles", roles)
                .claim("accountId", user.getId())
                .build();

        Payload payload = new Payload(claimsSet.toJSONObject());
        JWSObject jwsObject = new JWSObject(header, payload);

        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new AppException(ErrorCode.JWT_GENERATION_FAILED);
        }
    }


    private void saveLoginLog(String username, String ipAddress, String deviceInfo, boolean isSuccess, String reason) {
        log.info("ipAddress:"+ipAddress+" deviceInfo:"+deviceInfo);
        LoginLog log = LoginLog.builder()
                .username(username)
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .isSuccess(isSuccess)
                .failureReason(reason)
                .loginTime(LocalDateTime.now())
                .build();
        _loginLogRepository.save(log);
    }
    public String logout(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

            String jwtId = claims.getJWTID();
            Date expiryTime = claims.getExpirationTime();
            String username = claims.getSubject();

            if (expiryTime.after(new Date())) {
                InvalidatedToken invalidatedToken = InvalidatedToken.builder()
                        .id(jwtId)
                        .expiryTime(expiryTime)
                        .build();
                _invalidatedTokenRepository.save(invalidatedToken);
            }
            User user = _userRepository.findByUsername(username).orElse(null);
            if (user != null) {
                _refreshTokenRepository.deleteByUserId(user.getId());
            }

            return "Đăng xuất thành công!";
        } catch (java.text.ParseException e) {
            throw new AppException(ErrorCode.INVALID_ACCESS_TOKEN);
        }
    }
    @Transactional(readOnly = true)
    public List<UserResponse> getAll(){
        List<User> users = _userRepository.findAll();
        List<UserResponse> userResponses = new ArrayList<>();
        for(User user : users){
            Set<String> roleNames = user.getRoles() != null ?
                    user.getRoles().stream().map(Role::getRoleId).collect(Collectors.toSet()) :
                    Collections.emptySet();

            UserResponse response = UserResponse.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .fullName(user.getFullName())
                    .email(user.getEmail())
                    .avatar(user.getAvatar())
                    .isActive(user.isActive())
                    .isLocked(user.isLocked())
                    .status(user.getStatus() != null ? user.getStatus().name() : "UNKNOWN")
                    .roles(roleNames)
                    .createdAt(user.getCreatedAt())
                    .build();
            userResponses.add(response);
        }
        return userResponses;
    }

    public boolean toggleLockUser(String userId) {
        return toggleLockUser(userId, null);
    }

    public boolean toggleLockUser(String userId, Boolean targetLocked) {
        User user = _userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        boolean newLockedState = targetLocked != null ? targetLocked : !user.isLocked();
        user.setLocked(newLockedState);
        if (newLockedState) {
            user.setStatus(AccountStatus.LOCKED);
            user.setLockoutEnd(LocalDateTime.now().plusYears(10)); // Khóa cho đến khi Admin mở
        } else {
            user.setStatus(AccountStatus.ACTIVE);
            user.setLockoutEnd(null);
            user.setFailedLoginAttempts(0);
        }
        user.setUpdatedAt(LocalDateTime.now());
        _userRepository.save(user);
        return newLockedState;
    }

    public UserResponse getUserByToken(String token) throws ParseException {
        SignedJWT signedJWT = SignedJWT.parse(token);
        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
        String username =  claims.getSubject();
        User user = _userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }
        Set<String> roleNames = user.getRoles() != null ?
                user.getRoles().stream().map(Role::getRoleId).collect(Collectors.toSet()) :
                Collections.emptySet();

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .isActive(user.isActive())
                .isLocked(user.isLocked())
                .status(user.getStatus() != null ? user.getStatus().name() : "UNKNOWN")
                .roles(roleNames)
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(String userId) {
        User user = _userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Set<String> roleNames = user.getRoles() != null ?
                user.getRoles().stream().map(Role::getRoleId).collect(Collectors.toSet()) :
                Collections.emptySet();

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .isActive(user.isActive())
                .isLocked(user.isLocked())
                .status(user.getStatus() != null ? user.getStatus().name() : "UNKNOWN")
                .roles(roleNames)
                .createdAt(user.getCreatedAt())
                .build();
    }
}
