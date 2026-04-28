package com.trivia.features.users;

import com.trivia.core.exceptions.BadRequestException;
import com.trivia.core.exceptions.ResourceNotFoundException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class UsersService implements UserDetailsService {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    public UsersService(UsersRepository usersRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // --- UserDetailsService (Spring Security) ---

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return usersRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("No user found with email: " + email));
    }

    // --- Business methods ---

    public List<UserResponse> listAll() {
        return usersRepository.findAll()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    public UserResponse createUser(CreateUserRequest request) {
        if (usersRepository.findByEmail(request.email()).isPresent()) {
            throw new BadRequestException("Email already in use: " + request.email());
        }

        User user = new User();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setCreatedAt(Instant.now().getEpochSecond());

        return UserResponse.from(usersRepository.save(user));
    }
}
