package com.reloop.service;

import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.reloop.dto.UserRegistrationRequest;
import com.reloop.dto.UserResponse;
import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Pattern GSTIN_PATTERN =
            Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$");

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Transactional
    public UserResponse registerUser(UserRegistrationRequest request) {

        if (userRepository.existsByEmail(
                request.getEmail().trim().toLowerCase())) {
            throw new RuntimeException("Email already registered");
        }

        if (request.getRole() != Role.BUYER &&
                request.getRole() != Role.SUPPLIER) {
            throw new RuntimeException("Invalid registration role");
        }

        if (request.getRole() == Role.SUPPLIER &&
                (request.getOrganizationName() == null ||
                 request.getOrganizationName().isBlank())) {
            throw new IllegalArgumentException("Organization name is required");
        }

        String normalizedGstin = null;
        if (request.getRole() == Role.SUPPLIER) {
            if (request.getGstin() == null || request.getGstin().isBlank()) {
                throw new IllegalArgumentException("GSTIN is required for supplier registration");
            }
            normalizedGstin = request.getGstin().trim().toUpperCase(Locale.ROOT);
            if (!GSTIN_PATTERN.matcher(normalizedGstin).matches()) {
                throw new IllegalArgumentException("Invalid GSTIN format. Must be a 15-character GSTIN (e.g. 27AABCU9603R1ZM)");
            }
        }

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().trim().toLowerCase());

        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword()));

        User savedUser = userRepository.save(user);

        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(request.getRole());

        userRoleRepository.save(userRole);

        if (request.getRole() == Role.SUPPLIER) {

            BusinessProfile profile = new BusinessProfile();

            profile.setUser(savedUser);

            profile.setOrganizationName(
                    request.getOrganizationName().trim());

            profile.setBusinessType(request.getBusinessType());
            profile.setServiceArea(request.getServiceArea());
            profile.setGstin(normalizedGstin);
            profile.setGstinVerificationStatus(GstinVerificationStatus.PENDING);

            profile.setVerificationStatus(
                    VerificationStatus.PENDING);

            businessProfileRepository.save(profile);

            userRoleRepository.findByRole(Role.ADMIN).stream()
                    .map(UserRole::getUser)
                    .filter(User::isActive)
                    .forEach(admin -> notificationService.sendNotification(
                            admin.getId(),
                            "Supplier verification required",
                            request.getOrganizationName().trim()
                                    + " submitted a supplier profile for review."));
        }

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                request.getRole());
    }
}