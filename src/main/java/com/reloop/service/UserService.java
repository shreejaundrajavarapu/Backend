package com.reloop.service;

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

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final PasswordEncoder passwordEncoder;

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
            throw new RuntimeException("Organization name is required");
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

            profile.setVerificationStatus(
                    VerificationStatus.PENDING);

            businessProfileRepository.save(profile);
        }

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                request.getRole());
    }
}