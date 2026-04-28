package com.trivia.features.backoffice.register;

import com.trivia.core.auth.Role;
import com.trivia.core.exceptions.BadRequestException;
import com.trivia.features.backoffice.login.LoginResponse;
import com.trivia.features.users.User;
import com.trivia.features.users.UsersRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Self-service registration: creates a new account with the VIEWER role.
 *
 * Injects {@code UsersRepository} directly (documented T05→T04 dependency)
 * to avoid a Service→Service chain and stay close to the data.
 * {@code PasswordEncoder} comes from {@code core/auth/SecurityConfig} — allowed.
 */
@Service
public class RegisterService {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterService(UsersRepository usersRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.passwordEncoder  = passwordEncoder;
    }

    /**
     * Create a new user with role {@code VIEWER}.
     *
     * Returns {@link LoginResponse} so the caller ({@code BackofficeController}) stays within
     * the {@code backoffice} package boundary — no cross-feature import of {@code User} needed.
     *
     * @throws BadRequestException if the email is already registered
     */
    @Transactional
    public LoginResponse register(String email, String password) {
        if (usersRepository.findByEmail(email).isPresent()) {
            throw new BadRequestException("Email already in use: " + email);
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(Role.VIEWER);
        user.setCreatedAt(Instant.now().getEpochSecond());

        usersRepository.save(user);
        return new LoginResponse(user.getEmail(), user.getRole().name().toLowerCase());
    }
}
