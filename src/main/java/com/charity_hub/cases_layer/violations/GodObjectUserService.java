package com.charity_hub.cases_layer.violations;

import com.charity_hub.accounts.repository.UserRepository;
import com.charity_hub.accounts.repository.RoleRepository;
import com.charity_hub.accounts.repository.PermissionRepository;
import com.charity_hub.notifications.service.EmailService;
import com.charity_hub.notifications.service.SmsService;
import com.charity_hub.notifications.service.PushNotificationService;
import com.charity_hub.payments.service.WalletService;
import com.charity_hub.analytics.service.AnalyticsService;
import com.charity_hub.storage.service.FileStorageService;
import com.charity_hub.security.service.EncryptionService;
import com.charity_hub.audit.service.AuditLogService;
import com.charity_hub.cache.service.CacheService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/**
 * ❌ ANTI-PATTERN VIOLATION #1: GOD OBJECT ❌
 *
 * This file demonstrates the "God Object" anti-pattern.
 * Located in violations layer to show what NOT to do.
 */

@Service
public class GodObjectUserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final PushNotificationService pushNotificationService;
    private final WalletService walletService;
    private final AnalyticsService analyticsService;
    private final FileStorageService fileStorageService;
    private final EncryptionService encryptionService;
    private final AuditLogService auditLogService;
    private final CacheService cacheService;

    public GodObjectUserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            EmailService emailService,
            SmsService smsService,
            PushNotificationService pushNotificationService,
            WalletService walletService,
            AnalyticsService analyticsService,
            FileStorageService fileStorageService,
            EncryptionService encryptionService,
            AuditLogService auditLogService,
            CacheService cacheService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.emailService = emailService;
        this.smsService = smsService;
        this.pushNotificationService = pushNotificationService;
        this.walletService = walletService;
        this.analyticsService analyticsService;
        this.fileStorageService = fileStorageService;
        this.encryptionService = encryptionService;
        this.auditLogService = auditLogService;
        this.cacheService = cacheService;
    }

    // ========================================
    // USER REGISTRATION (100+ lines)
    // ========================================

    @Transactional
    public UserDTO registerUser(RegisterUserRequest request) {
        // Validate email
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email already registered");
        }

        // Validate phone
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new PhoneAlreadyExistsException("Phone already registered");
        }

        // Validate password strength
        if (!isPasswordStrong(request.getPassword())) {
            throw new WeakPasswordException("Password must be at least 8 characters with uppercase, lowercase, and numbers");
        }

        // Encrypt password
        String encryptedPassword = encryptionService.encrypt(request.getPassword());

        // Create user entity
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPassword(encryptedPassword);
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setNationalId(request.getNationalId());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setGender(request.getGender());
        user.setCountry(request.getCountry());
        user.setCity(request.getCity());
        user.setAddress(request.getAddress());
        user.setRegistrationDate(new Date());
        user.setStatus("PENDING_VERIFICATION");
        user.setEmailVerified(false);
        user.setPhoneVerified(false);

        // Assign default role
        Role defaultRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new RoleNotFoundException("Default role not found"));
        user.setRoles(Set.of(defaultRole));

        // Save user
        user = userRepository.save(user);

        // Create wallet
        WalletDTO wallet = walletService.createWallet(user.getId());
        user.setWalletId(wallet.getId());
        user = userRepository.save(user);

        // Generate verification codes
        String emailVerificationCode = generateVerificationCode();
        String phoneVerificationCode = generateVerificationCode();

        // Store verification codes in cache
        cacheService.set("email_verify:" + user.getId(), emailVerificationCode, 3600);
        cacheService.set("phone_verify:" + user.getId(), phoneVerificationCode, 3600);

        // Send welcome email
        emailService.sendEmail(
                user.getEmail(),
                "Welcome to Charity Hub!",
                buildWelcomeEmailTemplate(user, emailVerificationCode)
        );

        // Send SMS verification
        smsService.sendSms(
                user.getPhone(),
                "Your verification code is: " + phoneVerificationCode
        );

        // Send push notification (if FCM token provided)
        if (request.getFcmToken() != null) {
            user.setFcmToken(request.getFcmToken());
            pushNotificationService.send(
                    request.getFcmToken(),
                    "Welcome!",
                    "Thank you for joining Charity Hub"
            );
        }

        // Track analytics
        analyticsService.trackEvent("user_registered", Map.of(
                "user_id", user.getId(),
                "country", user.getCountry(),
                "registration_source", request.getSource()
        ));

        // Audit log
        auditLogService.log(
                "USER_REGISTRATION",
                user.getId(),
                "New user registered: " + user.getEmail()
        );

        return mapToDTO(user);
    }

    // ========================================
    // USER LOGIN (150+ lines)
    // ========================================

    @Transactional
    public LoginResponse login(LoginRequest request) {
        // Find user by email or phone
        User user = null;
        if (request.getEmail() != null) {
            user = userRepository.findByEmail(request.getEmail())
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));
        } else if (request.getPhone() != null) {
            user = userRepository.findByPhone(request.getPhone())
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));
        }

        // Check if account is locked
        if (user.getStatus().equals("LOCKED")) {
            auditLogService.log("LOGIN_ATTEMPT_LOCKED", user.getId(), "Login attempt on locked account");
            throw new AccountLockedException("Account is locked. Contact support.");
        }

        // Check if account is suspended
        if (user.getStatus().equals("SUSPENDED")) {
            throw new AccountSuspendedException("Account is suspended");
        }

        // Verify password
        boolean passwordMatch = encryptionService.verify(request.getPassword(), user.getPassword());
        if (!passwordMatch) {
            // Increment failed login attempts
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
            user.setLastFailedLogin(new Date());

            // Lock account after 5 failed attempts
            if (user.getFailedLoginAttempts() >= 5) {
                user.setStatus("LOCKED");
                emailService.sendEmail(
                        user.getEmail(),
                        "Account Locked",
                        "Your account has been locked due to multiple failed login attempts"
                );
                auditLogService.log("ACCOUNT_LOCKED", user.getId(), "Account locked after 5 failed attempts");
            }

            userRepository.save(user);
            throw new InvalidCredentialsException("Invalid credentials");
        }

        // Reset failed login attempts
        user.setFailedLoginAttempts(0);
        user.setLastLoginDate(new Date());
        user.setLastLoginIp(request.getIpAddress());

        // Update FCM token if provided
        if (request.getFcmToken() != null) {
            user.setFcmToken(request.getFcmToken());
        }

        userRepository.save(user);

        // Generate JWT token (simplified)
        String accessToken = generateAccessToken(user);
        String refreshToken = generateRefreshToken(user);

        // Store refresh token in cache
        cacheService.set("refresh_token:" + user.getId(), refreshToken, 604800); // 7 days

        // Get user permissions
        Set<String> permissions = getUserPermissions(user);

        // Track login analytics
        analyticsService.trackEvent("user_login", Map.of(
                "user_id", user.getId(),
                "login_method", request.getEmail() != null ? "email" : "phone",
                "device", request.getDeviceType()
        ));

        // Audit log
        auditLogService.log("USER_LOGIN", user.getId(), "User logged in from IP: " + request.getIpAddress());

        // Check if profile is complete
        boolean profileComplete = isProfileComplete(user);
        if (!profileComplete) {
            pushNotificationService.send(
                    user.getFcmToken(),
                    "Complete Your Profile",
                    "Complete your profile to unlock all features"
            );
        }

        return new LoginResponse(
                accessToken,
                refreshToken,
                mapToDTO(user),
                permissions,
                profileComplete
        );
    }

    // ========================================
    // UPDATE PROFILE (120+ lines)
    // ========================================

    @Transactional
    public UserDTO updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Track what changed for audit
        Map<String, String> changes = new HashMap<>();

        // Update basic info
        if (request.getFirstName() != null && !request.getFirstName().equals(user.getFirstName())) {
            changes.put("firstName", user.getFirstName() + " -> " + request.getFirstName());
            user.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null && !request.getLastName().equals(user.getLastName())) {
            changes.put("lastName", user.getLastName() + " -> " + request.getLastName());
            user.setLastName(request.getLastName());
        }

        if (request.getDateOfBirth() != null) {
            changes.put("dateOfBirth", "Updated");
            user.setDateOfBirth(request.getDateOfBirth());
        }

        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }

        // Update contact info
        if (request.getPhone() != null && !request.getPhone().equals(user.getPhone())) {
            // Check if new phone is already taken
            if (userRepository.existsByPhone(request.getPhone())) {
                throw new PhoneAlreadyExistsException("Phone already in use");
            }
            changes.put("phone", user.getPhone() + " -> " + request.getPhone());
            user.setPhone(request.getPhone());
            user.setPhoneVerified(false);

            // Send verification SMS
            String verificationCode = generateVerificationCode();
            cacheService.set("phone_verify:" + userId, verificationCode, 3600);
            smsService.sendSms(request.getPhone(), "Your verification code: " + verificationCode);
        }

        // Update address
        if (request.getCountry() != null) {
            user.setCountry(request.getCountry());
        }
        if (request.getCity() != null) {
            user.setCity(request.getCity());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }

        // Update profile picture
        if (request.getProfilePicture() != null) {
            // Delete old profile picture
            if (user.getProfilePictureUrl() != null) {
                fileStorageService.deleteFile(user.getProfilePictureUrl());
            }

            // Upload new profile picture
            String newProfilePictureUrl = fileStorageService.uploadFile(
                    request.getProfilePicture(),
                    "profile_pictures/" + userId
            );
            user.setProfilePictureUrl(newProfilePictureUrl);
            changes.put("profilePicture", "Updated");
        }

        user.setLastUpdated(new Date());
        user = userRepository.save(user);

        // Clear user cache
        cacheService.delete("user:" + userId);

        // Send notification about profile update
        emailService.sendEmail(
                user.getEmail(),
                "Profile Updated",
                "Your profile has been successfully updated"
        );

        // Track analytics
        analyticsService.trackEvent("profile_updated", Map.of(
                "user_id", userId,
                "fields_changed", changes.keySet()
        ));

        // Audit log
        auditLogService.log("PROFILE_UPDATE", userId, "Profile updated: " + changes);

        return mapToDTO(user);
    }

    // ========================================
    // CHANGE PASSWORD (100+ lines)
    // ========================================

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Verify current password
        boolean currentPasswordMatch = encryptionService.verify(
                request.getCurrentPassword(),
                user.getPassword()
        );

        if (!currentPasswordMatch) {
            auditLogService.log("PASSWORD_CHANGE_FAILED", userId, "Invalid current password");
            throw new InvalidPasswordException("Current password is incorrect");
        }

        // Validate new password strength
        if (!isPasswordStrong(request.getNewPassword())) {
            throw new WeakPasswordException("Password must be at least 8 characters");
        }

        // Check if new password is same as old
        if (request.getNewPassword().equals(request.getCurrentPassword())) {
            throw new SamePasswordException("New password must be different from current password");
        }

        // Check password history (prevent reuse of last 5 passwords)
        List<String> passwordHistory = getPasswordHistory(userId);
        for (String oldPassword : passwordHistory) {
            if (encryptionService.verify(request.getNewPassword(), oldPassword)) {
                throw new PasswordReusedException("Cannot reuse recent passwords");
            }
        }

        // Encrypt new password
        String encryptedPassword = encryptionService.encrypt(request.getNewPassword());

        // Save password to history
        savePasswordToHistory(userId, user.getPassword());

        // Update password
        user.setPassword(encryptedPassword);
        user.setPasswordChangedDate(new Date());
        userRepository.save(user);

        // Invalidate all sessions (logout from all devices)
        cacheService.delete("refresh_token:" + userId);
        cacheService.delete("access_token:" + userId + ":*");

        // Send notification email
        emailService.sendEmail(
                user.getEmail(),
                "Password Changed",
                "Your password has been successfully changed. If you didn't make this change, contact support immediately."
        );

        // Send SMS notification
        smsService.sendSms(
                user.getPhone(),
                "Your Charity Hub password was changed. Contact support if you didn't make this change."
        );

        // Send push notification
        if (user.getFcmToken() != null) {
            pushNotificationService.send(
                    user.getFcmToken(),
                    "Password Changed",
                    "Your password has been updated"
            );
        }

        // Track analytics
        analyticsService.trackEvent("password_changed", Map.of("user_id", userId));

        // Audit log
        auditLogService.log("PASSWORD_CHANGED", userId, "User changed password");
    }

    // ========================================
    // FORGOT PASSWORD (120+ lines)
    // ========================================

    public void initiatePasswordReset(ForgotPasswordRequest request) {
        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElse(null);

        // Always return success even if email doesn't exist (security best practice)
        if (user == null) {
            auditLogService.log("PASSWORD_RESET_UNKNOWN_EMAIL", null, "Password reset requested for unknown email: " + request.getEmail());
            return;
        }

        // Check if account is locked or suspended
        if (user.getStatus().equals("LOCKED") || user.getStatus().equals("SUSPENDED")) {
            auditLogService.log("PASSWORD_RESET_BLOCKED", user.getId(), "Password reset blocked for locked/suspended account");
            return;
        }

        // Generate reset token
        String resetToken = UUID.randomUUID().toString();

        // Store reset token in cache (expires in 1 hour)
        cacheService.set("password_reset:" + resetToken, user.getId().toString(), 3600);

        // Generate reset link
        String resetLink = "https://charityhub.com/reset-password?token=" + resetToken;

        // Send password reset email
        emailService.sendEmail(
                user.getEmail(),
                "Password Reset Request",
                buildPasswordResetEmailTemplate(user, resetLink)
        );

        // Send SMS notification
        smsService.sendSms(
                user.getPhone(),
                "Password reset requested for your Charity Hub account. Check your email for the reset link."
        );

        // Track analytics
        analyticsService.trackEvent("password_reset_initiated", Map.of("user_id", user.getId()));

        // Audit log
        auditLogService.log("PASSWORD_RESET_INITIATED", user.getId(), "Password reset initiated");
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        // Validate reset token
        String userIdStr = cacheService.get("password_reset:" + request.getToken());
        if (userIdStr == null) {
            throw new InvalidTokenException("Invalid or expired reset token");
        }

        UUID userId = UUID.fromString(userIdStr);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Validate new password
        if (!isPasswordStrong(request.getNewPassword())) {
            throw new WeakPasswordException("Password must be at least 8 characters");
        }

        // Encrypt new password
        String encryptedPassword = encryptionService.encrypt(request.getNewPassword());

        // Save old password to history
        savePasswordToHistory(userId, user.getPassword());

        // Update password
        user.setPassword(encryptedPassword);
        user.setPasswordChangedDate(new Date());
        userRepository.save(user);

        // Delete reset token
        cacheService.delete("password_reset:" + request.getToken());

        // Invalidate all sessions
        cacheService.delete("refresh_token:" + userId);

        // Send confirmation email
        emailService.sendEmail(
                user.getEmail(),
                "Password Reset Successful",
                "Your password has been successfully reset"
        );

        // Track analytics
        analyticsService.trackEvent("password_reset_completed", Map.of("user_id", userId));

        // Audit log
        auditLogService.log("PASSWORD_RESET_COMPLETED", userId, "Password reset completed");
    }

    // ========================================
    // VERIFY EMAIL/PHONE (80+ lines)
    // ========================================

    @Transactional
    public void verifyEmail(UUID userId, String verificationCode) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Get stored verification code
        String storedCode = cacheService.get("email_verify:" + userId);
        if (storedCode == null) {
            throw new ExpiredCodeException("Verification code expired");
        }

        if (!storedCode.equals(verificationCode)) {
            auditLogService.log("EMAIL_VERIFICATION_FAILED", userId, "Invalid verification code");
            throw new InvalidCodeException("Invalid verification code");
        }

        // Mark email as verified
        user.setEmailVerified(true);

        // Update status if both email and phone are verified
        if (user.isPhoneVerified()) {
            user.setStatus("ACTIVE");
        }

        userRepository.save(user);

        // Delete verification code
        cacheService.delete("email_verify:" + userId);

        // Send welcome email
        emailService.sendEmail(
                user.getEmail(),
                "Email Verified!",
                "Your email has been successfully verified"
        );

        // Track analytics
        analyticsService.trackEvent("email_verified", Map.of("user_id", userId));

        // Audit log
        auditLogService.log("EMAIL_VERIFIED", userId, "Email verified successfully");
    }

    @Transactional
    public void verifyPhone(UUID userId, String verificationCode) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        String storedCode = cacheService.get("phone_verify:" + userId);
        if (storedCode == null) {
            throw new ExpiredCodeException("Verification code expired");
        }

        if (!storedCode.equals(verificationCode)) {
            auditLogService.log("PHONE_VERIFICATION_FAILED", userId, "Invalid verification code");
            throw new InvalidCodeException("Invalid verification code");
        }

        user.setPhoneVerified(true);

        if (user.isEmailVerified()) {
            user.setStatus("ACTIVE");
        }

        userRepository.save(user);
        cacheService.delete("phone_verify:" + userId);

        smsService.sendSms(user.getPhone(), "Your phone has been verified!");

        analyticsService.trackEvent("phone_verified", Map.of("user_id", userId));
        auditLogService.log("PHONE_VERIFIED", userId, "Phone verified successfully");
    }

    // ========================================
    // USER ROLES & PERMISSIONS (100+ lines)
    // ========================================

    @Transactional
    public void assignRole(UUID userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException("Role not found"));

        user.getRoles().add(role);
        userRepository.save(user);

        // Clear permissions cache
        cacheService.delete("user_permissions:" + userId);

        emailService.sendEmail(
                user.getEmail(),
                "New Role Assigned",
                "You have been assigned the role: " + roleName
        );

        analyticsService.trackEvent("role_assigned", Map.of(
                "user_id", userId,
                "role", roleName
        ));

        auditLogService.log("ROLE_ASSIGNED", userId, "Role assigned: " + roleName);
    }

    @Transactional
    public void removeRole(UUID userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException("Role not found"));

        user.getRoles().remove(role);
        userRepository.save(user);

        cacheService.delete("user_permissions:" + userId);

        auditLogService.log("ROLE_REMOVED", userId, "Role removed: " + roleName);
    }

    public Set<String> getUserPermissions(User user) {
        // Check cache first
        String cacheKey = "user_permissions:" + user.getId();
        String cachedPermissions = cacheService.get(cacheKey);

        if (cachedPermissions != null) {
            return parsePermissions(cachedPermissions);
        }

        // Load from database
        Set<String> permissions = new HashSet<>();
        for (Role role : user.getRoles()) {
            List<Permission> rolePermissions = permissionRepository.findByRole(role);
            for (Permission permission : rolePermissions) {
                permissions.add(permission.getName());
            }
        }

        // Cache for 1 hour
        cacheService.set(cacheKey, String.join(",", permissions), 3600);

        return permissions;
    }

    // ========================================
    // ACCOUNT MANAGEMENT (80+ lines)
    // ========================================

    @Transactional
    public void deactivateAccount(UUID userId, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        user.setStatus("DEACTIVATED");
        user.setDeactivationDate(new Date());
        user.setDeactivationReason(reason);
        userRepository.save(user);

        // Invalidate all sessions
        cacheService.delete("refresh_token:" + userId);

        emailService.sendEmail(
                user.getEmail(),
                "Account Deactivated",
                "Your account has been deactivated. You can reactivate it anytime by logging in."
        );

        analyticsService.trackEvent("account_deactivated", Map.of(
                "user_id", userId,
                "reason", reason
        ));

        auditLogService.log("ACCOUNT_DEACTIVATED", userId, "Account deactivated: " + reason);
    }

    @Transactional
    public void suspendAccount(UUID userId, String reason, int durationDays) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        user.setStatus("SUSPENDED");
        user.setSuspensionDate(new Date());
        user.setSuspensionReason(reason);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, durationDays);
        user.setSuspensionEndDate(cal.getTime());

        userRepository.save(user);

        cacheService.delete("refresh_token:" + userId);

        emailService.sendEmail(
                user.getEmail(),
                "Account Suspended",
                "Your account has been suspended for " + durationDays + " days. Reason: " + reason
        );

        auditLogService.log("ACCOUNT_SUSPENDED", userId, "Account suspended for " + durationDays + " days: " + reason);
    }

    @Transactional
    public void deleteAccount(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Delete profile picture
        if (user.getProfilePictureUrl() != null) {
            fileStorageService.deleteFile(user.getProfilePictureUrl());
        }

        // Anonymize user data (GDPR compliance)
        user.setEmail("deleted_" + userId + "@deleted.com");
        user.setPhone(null);
        user.setFirstName("Deleted");
        user.setLastName("User");
        user.setNationalId(null);
        user.setStatus("DELETED");
        user.setDeletionDate(new Date());

        userRepository.save(user);

        // Clear all cache
        cacheService.delete("user:" + userId);
        cacheService.delete("user_permissions:" + userId);
        cacheService.delete("refresh_token:" + userId);

        analyticsService.trackEvent("account_deleted", Map.of("user_id", userId));
        auditLogService.log("ACCOUNT_DELETED", userId, "Account permanently deleted");
    }

    // ========================================
    // HELPER METHODS (200+ lines of utility methods)
    // ========================================

    private boolean isPasswordStrong(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        return hasUpper && hasLower && hasDigit;
    }

    private String generateVerificationCode() {
        return String.format("%06d", new Random().nextInt(999999));
    }

    private String generateAccessToken(User user) {
        // Simplified - in reality would use JWT library
        return "access_" + UUID.randomUUID().toString();
    }

    private String generateRefreshToken(User user) {
        return "refresh_" + UUID.randomUUID().toString();
    }

    private boolean isProfileComplete(User user) {
        return user.getFirstName() != null &&
               user.getLastName() != null &&
               user.getDateOfBirth() != null &&
               user.getGender() != null &&
               user.getCountry() != null &&
               user.getCity() != null &&
               user.getProfilePictureUrl() != null;
    }

    private List<String> getPasswordHistory(UUID userId) {
        // In reality, would query password_history table
        return new ArrayList<>();
    }

    private void savePasswordToHistory(UUID userId, String password) {
        // In reality, would save to password_history table
    }

    private Set<String> parsePermissions(String permissionsStr) {
        return new HashSet<>(Arrays.asList(permissionsStr.split(",")));
    }

    private String buildWelcomeEmailTemplate(User user, String verificationCode) {
        return String.format("""
                <html>
                <body>
                    <h1>Welcome %s!</h1>
                    <p>Your verification code is: <strong>%s</strong></p>
                </body>
                </html>
                """, user.getFirstName(), verificationCode);
    }

    private String buildPasswordResetEmailTemplate(User user, String resetLink) {
        return String.format("""
                <html>
                <body>
                    <h1>Password Reset Request</h1>
                    <p>Click the link to reset your password:</p>
                    <a href="%s">Reset Password</a>
                </body>
                </html>
                """, resetLink);
    }

    private UserDTO mapToDTO(User user) {
        return new UserDTO(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getFirstName(),
                user.getLastName(),
                user.getProfilePictureUrl(),
                user.getStatus(),
                user.isEmailVerified(),
                user.isPhoneVerified()
        );
    }

    // ========================================
    // EVEN MORE METHODS...
    // This could easily reach 1500-2000 lines with:
    // - User search/filtering
    // - Export user data
    // - Import users from CSV
    // - Send bulk notifications
    // - Generate reports
    // - Handle user preferences
    // - Manage user sessions
    // - Handle 2FA
    // - Social login integration
    // - And many more...
    // ========================================

    /**
     * PROBLEMS WITH THIS APPROACH:
     *
     * 1. SINGLE RESPONSIBILITY VIOLATION
     *    - Handles registration, login, password management, verification,
     *      roles, permissions, account management, notifications, etc.
     *
     * 2. TOO MANY DEPENDENCIES (12!)
     *    - Hard to mock in tests
     *    - Tight coupling to many modules
     *    - Changes in any dependency affect this class
     *
     * 3. MASSIVE FILE SIZE (1000-2000 lines)
     *    - Hard to understand
     *    - Hard to navigate
     *    - Difficult to maintain
     *
     * 4. TESTING NIGHTMARE
     *    - Need to mock 12 dependencies
     *    - Complex test setup
     *    - Hard to isolate failures
     *
     * 5. VIOLATES OPEN/CLOSED PRINCIPLE
     *    - Adding new features requires modifying this huge class
     *    - High risk of breaking existing functionality
     *
     * BETTER APPROACH:
     * Split into focused services:
     * - UserRegistrationService
     * - UserAuthenticationService
     * - PasswordManagementService
     * - UserVerificationService
     * - UserProfileService
     * - UserRoleService
     * - AccountManagementService
     *
     * OR use architectural patterns like:
     * - Hexagonal Architecture (use cases)
     * - CQRS (separate commands and queries)
     * - Domain-Driven Design (aggregate roots)
     */
}
