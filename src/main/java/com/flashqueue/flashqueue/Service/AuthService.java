package com.flashqueue.flashqueue.Service;

import com.flashqueue.flashqueue.Config.JwtService;
import com.flashqueue.flashqueue.Dto.AuthResponse;
import com.flashqueue.flashqueue.Dto.LoginRequest;
import com.flashqueue.flashqueue.Dto.RegisterRequest;
import com.flashqueue.flashqueue.Entity.Role;
import com.flashqueue.flashqueue.Entity.User;
import com.flashqueue.flashqueue.Exception.DuplicateResourceException;
import com.flashqueue.flashqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered: " + email);
        }

        User user = User.builder()
                .fullName(req.fullName())
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))   // hash, never store plain
                .role(Role.USER)
                .build();
        userRepository.save(user);

        return new AuthResponse(jwtService.generateToken(email), "Bearer", email, user.getRole().name());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();

        // Throws BadCredentialsException if the email or password is wrong
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, req.password()));

        User user = userRepository.findByEmail(email).orElseThrow();
        return new AuthResponse(jwtService.generateToken(email), "Bearer", email, user.getRole().name());
    }
}