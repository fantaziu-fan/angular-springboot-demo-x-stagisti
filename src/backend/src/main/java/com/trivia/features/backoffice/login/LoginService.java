package com.trivia.features.backoffice.login;

import com.trivia.core.auth.JwtUtil;
import com.trivia.core.auth.Role;
import com.trivia.core.exceptions.UnauthorizedException;
import com.trivia.features.users.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Handles all token lifecycle operations: login, refresh (with rotation), logout.
 *
 * Dependency on {@code features/users.User} is intentional and documented in
 * tasks.md (T05 depends on T04). The coupling is limited to reading id/email/role
 * from the principal returned by AuthenticationManager — no direct UsersService call.
 */
@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final RefreshTokenRepository refreshTokenRepository;

    public LoginService(
            AuthenticationManager authenticationManager,
            JwtUtil jwtUtil,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.authenticationManager   = authenticationManager;
        this.jwtUtil                 = jwtUtil;
        this.refreshTokenRepository  = refreshTokenRepository;
    }

    /**
     * Verify credentials via {@link AuthenticationManager} (BCrypt check through
     * DaoAuthenticationProvider + UsersService). On success, issue and persist a
     * new token pair.
     *
     * Throws {@code BadCredentialsException} (Spring Security) on failure —
     * caught by {@code GlobalExceptionHandler} and mapped to 401.
     */
    @Transactional
    public TokenPair login(String email, String password) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password)
        );

        // DaoAuthenticationProvider loads the User entity as principal.
        User user = (User) auth.getPrincipal();

        // Passive cleanup of stale tokens before issuing new ones.
        refreshTokenRepository.deleteExpiredBefore(Instant.now().getEpochSecond());

        return issueTokenPair(user.getId(), user.getEmail(), user.getRole());
    }

    /**
     * Validate the refresh token (DB lookup + expiry check + JWT signature),
     * then rotate: delete the old token and issue a fresh pair.
     *
     * Both delete and insert run in the same transaction — atomic on SQLite WAL.
     */
    @Transactional
    public TokenPair refresh(String oldRefreshToken) {
        if (oldRefreshToken == null || oldRefreshToken.isBlank()) {
            throw new UnauthorizedException("Missing refresh token");
        }

        // Primary check: token must exist in DB (proves it was issued by us
        // and hasn't already been rotated or revoked).
        RefreshToken stored = refreshTokenRepository.findById(oldRefreshToken)
                .orElseThrow(() -> new UnauthorizedException("Invalid or already used refresh token"));

        long now = Instant.now().getEpochSecond();
        if (stored.getExpiresAt() < now) {
            refreshTokenRepository.delete(stored);
            throw new UnauthorizedException("Refresh token expired");
        }

        // Secondary check: JWT signature must be valid (detects token tampering).
        Claims claims;
        try {
            claims = jwtUtil.validateAndExtract(oldRefreshToken);
        } catch (JwtException ex) {
            refreshTokenRepository.delete(stored);
            throw new UnauthorizedException("Invalid refresh token signature");
        }

        // Rotation: remove old record before issuing the replacement.
        refreshTokenRepository.delete(stored);

        Long userId = jwtUtil.extractUserId(claims);
        String email = jwtUtil.extractEmail(claims);
        Role role   = jwtUtil.extractRole(claims);

        return issueTokenPair(userId, email, role);
    }

    /**
     * Revoke the refresh token and signal the controller to clear both cookies.
     *
     * @param refreshTokenStr value from the {@code refresh_token} cookie (may be null)
     * @param userId          fallback — userId extracted from the access token cookie;
     *                        used to delete all tokens for the user if the cookie was absent
     */
    @Transactional
    public void logout(String refreshTokenStr, Long userId) {
        if (refreshTokenStr != null && !refreshTokenStr.isBlank()) {
            // Fast path: delete the exact record by PK.
            // findById + delete avoids the EmptyResultDataAccessException that
            // deleteById would throw for an already-revoked/expired token.
            refreshTokenRepository.findById(refreshTokenStr)
                    .ifPresent(refreshTokenRepository::delete);
        } else if (userId != null) {
            // Fallback: revoke ALL tokens for this user (browser cleared cookies
            // before calling logout, or refresh cookie was HttpOnly and missing).
            refreshTokenRepository.deleteAllByUserId(userId);
        }
        // If both are null the request is still valid — cookies will be cleared by the controller.
    }

    // --- private ---

    private TokenPair issueTokenPair(Long userId, String email, Role role) {
        long now = Instant.now().getEpochSecond();
        // Compute expiry in epoch seconds to match the JWT embedded exp claim.
        long refreshExpiresAt = now + jwtUtil.getRefreshExpiryMs() / 1000;

        String accessToken  = jwtUtil.generateAccessToken(userId, email, role);
        String refreshToken = jwtUtil.generateRefreshToken(userId, email, role);

        RefreshToken rt = new RefreshToken();
        rt.setToken(refreshToken);
        rt.setUserId(userId);
        rt.setExpiresAt(refreshExpiresAt);
        rt.setCreatedAt(now);
        refreshTokenRepository.save(rt);

        return new TokenPair(accessToken, refreshToken, email, role);
    }
}
