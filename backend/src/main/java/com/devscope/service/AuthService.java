package com.devscope.service;

import com.devscope.dto.auth.*;
import com.devscope.dto.common.MessageResponse;
import com.devscope.entity.*;
import com.devscope.entity.enums.ConnectionStatus;
import com.devscope.entity.enums.PlatformType;
import com.devscope.entity.enums.Role;
import com.devscope.exception.ApiException;
import com.devscope.mapper.ProfileMapper;
import com.devscope.repository.*;
import com.devscope.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final ConnectedAccountRepository connectedAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final long resetExpirationMinutes;
    private final boolean exposeDevResetToken;

    public AuthService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordResetTokenRepository passwordResetTokenRepository,
        ConnectedAccountRepository connectedAccountRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthenticationManager authenticationManager,
        @Value("${app.password-reset.expiration-minutes:30}") long resetExpirationMinutes,
        @Value("${app.password-reset.expose-dev-token:false}") boolean exposeDevResetToken
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.connectedAccountRepository = connectedAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.resetExpirationMinutes = resetExpirationMinutes;
        this.exposeDevResetToken = exposeDevResetToken;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req, String userAgent) {
        String email = req.email().trim().toLowerCase();
        String username = req.username().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An account with this email already exists.");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "This username is already taken.");
        }

        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.USER);
        user.setEnabled(true);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFullName(req.fullName() != null && !req.fullName().isBlank() ? req.fullName().trim() : username);
        profile.setTargetRole(req.targetRole() != null && !req.targetRole().isBlank()
            ? req.targetRole().trim()
            : "Software Engineer");
        profile = userProfileRepository.save(profile);

        // Initialize honest NOT_CONNECTED rows for each supported integration
        for (PlatformType platform : List.of(
            PlatformType.GITHUB,
            PlatformType.LEETCODE,
            PlatformType.CODEFORCES,
            PlatformType.GEEKSFORGEEKS,
            PlatformType.HACKERRANK
        )) {
            ConnectedAccount acc = new ConnectedAccount();
            acc.setUser(user);
            acc.setPlatform(platform);
            acc.setConnectionStatus(ConnectionStatus.NOT_CONNECTED);
            connectedAccountRepository.save(acc);
        }

        return issueTokens(user, profile, userAgent);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String userAgent) {
        String identifier = req.identifier().trim();
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(identifier, req.password())
        );

        User user = userRepository.findByEmailIgnoreCase(identifier)
            .or(() -> userRepository.findByUsernameIgnoreCase(identifier))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid credentials."));

        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        return issueTokens(user, profile, userAgent);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest req, String userAgent) {
        String hash = jwtService.hashToken(req.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid."));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "Session expired. Please sign in again.");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        User user = existing.getUser();
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        return issueTokens(user, profile, userAgent);
    }

    @Transactional
    public MessageResponse logout(Long userId) {
        refreshTokenRepository.revokeAllActiveByUserId(userId);
        return new MessageResponse("Signed out successfully.");
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest req) {
        String genericMsg = "If an account exists for that email, a password reset token has been generated.";
        String devToken = null;

        var userOpt = userRepository.findByEmailIgnoreCase(req.email().trim());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String rawToken = jwtService.generateOpaqueToken();
            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(user);
            prt.setTokenHash(jwtService.hashToken(rawToken));
            prt.setExpiresAt(Instant.now().plus(resetExpirationMinutes, ChronoUnit.MINUTES));
            prt.setUsed(false);
            passwordResetTokenRepository.save(prt);

            // In production, send via SMTP mail service. Never log plaintext tokens in prod.
            if (exposeDevResetToken) {
                log.info("[DEV ONLY] Password reset token generated for userId={}", user.getId());
                devToken = rawToken;
            }
        }
        return new MessageResponse(genericMsg, devToken);
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        String hash = jwtService.hashToken(req.token().trim());
        PasswordResetToken prt = passwordResetTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Invalid or expired reset token."));

        if (prt.isUsed() || prt.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EXPIRED_RESET_TOKEN", "This reset token has expired or already been used.");
        }

        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);

        prt.setUsed(true);
        passwordResetTokenRepository.save(prt);

        // Revoke all existing sessions for security
        refreshTokenRepository.revokeAllActiveByUserId(user.getId());
        return new MessageResponse("Password reset successfully. Please sign in with your new password.");
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        return ProfileMapper.toUserSummary(user, profile);
    }

    private AuthResponse issueTokens(User user, UserProfile profile, String userAgent) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getUsername(), user.getRole().name());
        String rawRefreshToken = jwtService.generateOpaqueToken();

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(jwtService.hashToken(rawRefreshToken));
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        rt.setRevoked(false);
        if (userAgent != null && userAgent.length() > 300) {
            rt.setUserAgent(userAgent.substring(0, 300));
        } else {
            rt.setUserAgent(userAgent);
        }
        refreshTokenRepository.save(rt);

        return new AuthResponse(
            accessToken,
            rawRefreshToken,
            "Bearer",
            jwtService.getAccessExpirationMs(),
            ProfileMapper.toUserSummary(user, profile)
        );
    }
}
