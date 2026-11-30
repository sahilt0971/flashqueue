package com.flashqueue.flashqueue.Controller;

import com.flashqueue.flashqueue.Dto.AuthResponse;
import com.flashqueue.flashqueue.Dto.LoginRequest;
import com.flashqueue.flashqueue.Dto.RegisterRequest;
import com.flashqueue.flashqueue.Service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    // Protected endpoint: proves the JWT filter works.
    // @AuthenticationPrincipal gives you the logged-in user.
    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal UserDetails user) {
        return Map.of(
                "email", user.getUsername(),
                "authorities", user.getAuthorities().toString()
        );
    }
}