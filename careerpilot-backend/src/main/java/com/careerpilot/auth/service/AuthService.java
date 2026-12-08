package com.careerpilot.auth.service;

import com.careerpilot.auth.dto.AuthResponse;
import com.careerpilot.auth.dto.LoginRequest;
import com.careerpilot.auth.dto.RefreshTokenRequest;
import com.careerpilot.auth.dto.RegisterRequest;
import com.careerpilot.auth.entity.RefreshSession;
import com.careerpilot.auth.entity.Role;
import com.careerpilot.auth.entity.User;
import com.careerpilot.auth.repository.RefreshSessionRepository;
import com.careerpilot.auth.repository.RoleRepository;
import com.careerpilot.auth.repository.UserRepository;
import com.careerpilot.auth.security.CustomUserDetailsService;
import com.careerpilot.auth.security.JwtTokenProvider;
import com.careerpilot.shared.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEFAULT_STUDENT_ROLE = "STUDENT";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshSessionRepository refreshSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already registered: " + normalizedEmail);
        }

        // Public registration is strictly locked to STUDENT regardless of client payload
        Role studentRole = roleRepository.findByName(DEFAULT_STUDENT_ROLE)
                .orElseThrow(() -> new IllegalStateException("Default STUDENT role not found"));

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(studentRole)
                .active(true)
                .build();

        User savedUser = userRepository.save(user);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        String accessToken = tokenProvider.generateAccessToken(authentication, savedUser.getId());
        String refreshToken = tokenProvider.generateRefreshToken(savedUser.getEmail(), savedUser.getId());
        persistRefreshSession(savedUser, refreshToken, null);

        return buildAuthResponse(savedUser, accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String accessToken = tokenProvider.generateAccessToken(authentication, user.getId());
        String refreshToken = tokenProvider.generateRefreshToken(user.getEmail(), user.getId());
        persistRefreshSession(user, refreshToken, null);

        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        return refreshToken(request.getRefreshToken());
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public AuthResponse refreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || !tokenProvider.validateToken(rawRefreshToken)
                || !tokenProvider.isRefreshToken(rawRefreshToken)) {
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }

        OffsetDateTime now = OffsetDateTime.now();
        String tokenHash = sha256Hex(rawRefreshToken);

        RefreshSession session = refreshSessionRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired refresh token"));

        User user = session.getUser();
        if (session.getRevokedAt() != null) {
            // Reuse of a rotated/revoked refresh token compromises the session chain
            refreshSessionRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new IllegalArgumentException("Refresh token reuse detected. Please log in again.");
        }

        if (session.getExpiresAt().isBefore(now) || !user.isActive()) {
            session.setRevokedAt(now);
            refreshSessionRepository.save(session);
            throw new IllegalArgumentException("Refresh session is expired or account is inactive");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities()
        );

        String newAccessToken = tokenProvider.generateAccessToken(authentication, user.getId());
        String newRefreshToken = tokenProvider.generateRefreshToken(user.getEmail(), user.getId());

        session.setRevokedAt(now);
        session.setLastUsedAt(now);
        refreshSessionRepository.save(session);

        persistRefreshSession(user, newRefreshToken, session.getId());

        return buildAuthResponse(user, newAccessToken, newRefreshToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = sha256Hex(rawRefreshToken);
        refreshSessionRepository.findByTokenHash(tokenHash).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(OffsetDateTime.now());
                refreshSessionRepository.save(session);
            }
        });
    }

    private void persistRefreshSession(User user, String rawRefreshToken, Long rotatedFromId) {
        OffsetDateTime now = OffsetDateTime.now();
        RefreshSession session = RefreshSession.builder()
                .user(user)
                .tokenHash(sha256Hex(rawRefreshToken))
                .issuedAt(now)
                .expiresAt(now.plus(tokenProvider.getJwtRefreshExpirationMs(), ChronoUnit.MILLIS))
                .rotatedFromId(rotatedFromId)
                .build();
        refreshSessionRepository.save(session);
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(tokenProvider.getJwtExpirationMs())
                .userId(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().getName())
                .build();
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.toLowerCase().trim();
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
