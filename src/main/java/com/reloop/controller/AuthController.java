package com.reloop.controller;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.CurrentUserResponse;
import com.reloop.dto.UserRegistrationRequest;
import com.reloop.dto.UserResponse;
import com.reloop.entity.User;
import com.reloop.repository.UserRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.security.JwtService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.EmailOtpService;
import com.reloop.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final EmailOtpService emailOtpService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record OtpRequest(
            @NotBlank @Email String email
    ) {}

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        Authentication authentication =
                authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                        normalizedEmail,
                        request.password()
                    )
                );

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails);

        List<String> roles = userDetails.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        User user = userRepository.findByEmail(normalizedEmail).orElseThrow();
        CurrentUserResponse userDto = dtoMapper.toCurrentUser(user);

        return new AuthResponse(
                token,
                "Bearer",
                userDto.id(),
                userDto.name(),
                userDetails.getUsername(),
                roles,
                userDto
        );
    }

    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser() {
        User currentUser = currentUserService.getCurrentUser();
        return ResponseEntity.ok(dtoMapper.toCurrentUser(currentUser));
    }

    // Send registration OTP
    @PostMapping("/register/send-otp")
    public ResponseEntity<?> sendOtp(
            @Valid @RequestBody OtpRequest request) {

        String email = request.email()
                .trim().toLowerCase(Locale.ROOT);

        emailOtpService.generateAndSendOtp(email);

        return ResponseEntity.ok(
                Map.of("message", "OTP sent to your email if it is available for registration.")
        );
    }

    // Verify OTP and register
    @PostMapping("/register/verify-otp")
    public ResponseEntity<?> register(
            @Valid @RequestBody UserRegistrationRequest request) {

        String email = request.getEmail()
                .trim().toLowerCase(Locale.ROOT);

        if (!emailOtpService.verifyOtp(email, request.getOtp())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Invalid or expired OTP."));
        }

        try {
            UserResponse response = userService.registerUser(request);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);

        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", exception.getMessage()));
        }
    }

    public record AuthResponse(
            String token,
            String tokenType,
            Long id,
            String name,
            String email,
            List<String> roles,
            CurrentUserResponse user
    ) {}
}
