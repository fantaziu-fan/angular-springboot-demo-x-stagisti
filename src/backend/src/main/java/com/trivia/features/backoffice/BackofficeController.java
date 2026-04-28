package com.trivia.features.backoffice;

import com.trivia.core.auth.JwtUtil;
import com.trivia.features.backoffice.login.LoginRequest;
import com.trivia.features.backoffice.login.LoginResponse;
import com.trivia.features.backoffice.login.LoginService;
import com.trivia.features.backoffice.login.TokenPair;
import com.trivia.features.backoffice.register.RegisterRequest;
import com.trivia.features.backoffice.register.RegisterService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * Single controller for all /auth/* endpoints.
 *
 * Responsibilities:
 *  - Read/write HTTP cookies (access_token, refresh_token)
 *  - Delegate all business logic to LoginService / RegisterService
 *  - Map service results to HTTP responses
 *
 * Cookie spec (from architecture.md §Auth Design):
 *  - access_token  : SameSite=Strict, NOT HttpOnly (FE reads role from JWT)
 *  - refresh_token : SameSite=Strict, HttpOnly
 */
@RestController
@RequestMapping("/auth")
public class BackofficeController {

    private static final String COOKIE_ACCESS  = "access_token";
    private static final String COOKIE_REFRESH = "refresh_token";

    private final LoginService    loginService;
    private final RegisterService registerService;
    private final JwtUtil         jwtUtil;

    public BackofficeController(
            LoginService loginService,
            RegisterService registerService,
            JwtUtil jwtUtil
    ) {
        this.loginService    = loginService;
        this.registerService = registerService;
        this.jwtUtil         = jwtUtil;
    }

    // -------------------------------------------------------------------------
    // POST /auth/login   (public — SecurityConfig.permitAll)
    // -------------------------------------------------------------------------

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        TokenPair pair = loginService.login(request.email(), request.password());
        setTokenCookies(response, pair.accessToken(), pair.refreshToken());
        return ResponseEntity.ok(toResponse(pair));
    }

    // -------------------------------------------------------------------------
    // POST /auth/refresh  (public — refresh_token cookie is the credential)
    // -------------------------------------------------------------------------

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            HttpServletRequest  request,
            HttpServletResponse response
    ) {
        String oldRefreshToken = extractCookie(request, COOKIE_REFRESH);
        TokenPair pair = loginService.refresh(oldRefreshToken);
        setTokenCookies(response, pair.accessToken(), pair.refreshToken());
        return ResponseEntity.ok(toResponse(pair));
    }

    // -------------------------------------------------------------------------
    // POST /auth/logout  (authenticated — JwtFilter + SecurityConfig enforce this)
    // -------------------------------------------------------------------------

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest  request,
            HttpServletResponse response
    ) {
        String refreshToken = extractCookie(request, COOKIE_REFRESH);
        // Best-effort: extract userId from the already-validated access token
        // so LoginService can fall back to deleting all tokens for the user.
        Long userId = extractUserIdFromAccessCookie(request);

        loginService.logout(refreshToken, userId);
        clearTokenCookies(response);
        return ResponseEntity.noContent().build();
    }

    // -------------------------------------------------------------------------
    // POST /auth/register  (public)
    // -------------------------------------------------------------------------

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        LoginResponse body = registerService.register(request.email(), request.password());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(body);
    }

    // =========================================================================
    // Cookie helpers
    // =========================================================================

    private void setTokenCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildAccessCookie(accessToken).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, buildRefreshCookie(refreshToken).toString());
    }

    private void clearTokenCookies(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                ResponseCookie.from(COOKIE_ACCESS, "")
                        .path("/").maxAge(0).sameSite("Strict").build()
                        .toString());
        response.addHeader(HttpHeaders.SET_COOKIE,
                ResponseCookie.from(COOKIE_REFRESH, "")
                        .path("/").maxAge(0).httpOnly(true).sameSite("Strict").build()
                        .toString());
    }

    /** access_token: NOT HttpOnly so Angular can read role/email from the JWT payload. */
    private ResponseCookie buildAccessCookie(String value) {
        return ResponseCookie.from(COOKIE_ACCESS, value)
                .httpOnly(false)
                .path("/")
                .maxAge(jwtUtil.getAccessExpiryMs() / 1000)
                .sameSite("Strict")
                .build();
    }

    /** refresh_token: HttpOnly — only the browser sends it; JS cannot read it. */
    private ResponseCookie buildRefreshCookie(String value) {
        return ResponseCookie.from(COOKIE_REFRESH, value)
                .httpOnly(true)
                .path("/")
                .maxAge(jwtUtil.getRefreshExpiryMs() / 1000)
                .sameSite("Strict")
                .build();
    }

    private String extractCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        return Arrays.stream(cookies)
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    /**
     * Re-parse the access_token cookie to get userId for the logout fallback.
     * The token was already validated by JwtFilter, so re-parsing is cheap and safe.
     * Returns null on any parse error (logout still proceeds — cookies are cleared).
     */
    private Long extractUserIdFromAccessCookie(HttpServletRequest request) {
        String accessToken = extractCookie(request, COOKIE_ACCESS);
        if (accessToken == null) return null;
        try {
            Claims claims = jwtUtil.validateAndExtract(accessToken);
            return jwtUtil.extractUserId(claims);
        } catch (JwtException ex) {
            return null;
        }
    }

    private LoginResponse toResponse(TokenPair pair) {
        return new LoginResponse(pair.email(), pair.role().name().toLowerCase());
    }
}
