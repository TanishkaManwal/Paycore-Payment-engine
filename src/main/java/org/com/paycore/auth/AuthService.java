package org.com.paycore.auth;

import org.com.paycore.account.AccountService;
import org.com.paycore.auth.dto.AuthResponse;
import org.com.paycore.auth.dto.LoginRequest;
import org.com.paycore.auth.dto.RegisterRequest;
import org.com.paycore.common.exception.BadRequestException;
import org.com.paycore.user.Role;
import org.com.paycore.user.User;
import org.com.paycore.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Register a user AND create their wallet in one transaction. If wallet
     * creation failed we would not want a user with no wallet, so they share a
     * transaction boundary.
     */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new BadRequestException("Email already registered");
        }
        User user = userRepository.save(User.builder()
                .email(req.email())
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName())
                .role(Role.USER)
                .build());

        accountService.createUserWallet(user.getId());

        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(user.getId(), user.getEmail(), token, jwtService.getExpirationMs());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email())
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            // Same generic message whether email or password is wrong: don't
            // leak which accounts exist.
            throw new BadRequestException("Invalid credentials");
        }
        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(user.getId(), user.getEmail(), token, jwtService.getExpirationMs());
    }
}
