package com.reloop.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.dto.ApiDtos.AdminUserResponse;
import com.reloop.dto.ApiDtos.CreateVerifierRequest;
import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.entity.UserRole;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.repository.UserRepository;
import com.reloop.repository.UserRoleRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final Set<Role> ALLOWED_ROLES =
            Set.of(Role.SUPPLIER, Role.NETWORK_VERIFIER);

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getManagedUsers() {
        return userRepository.findAllWithRoles().stream()
                .filter(this::isManagedUser)
                .map(this::toAdminUserResponse)
                .toList();
    }

    @Transactional
    public AdminUserResponse setUserActive(Long userId, Boolean active) {
        if (active == null) {
            throw new IllegalArgumentException("Account status is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        List<Role> roles = user.getUserRoles().stream()
                .map(userRole -> userRole.getRole())
                .toList();

        if (roles.stream().anyMatch(role -> !ALLOWED_ROLES.contains(role))
                || roles.stream().noneMatch(ALLOWED_ROLES::contains)) {
            throw new IllegalArgumentException(
                    "Only Supplier and Network Verifier accounts can be managed here");
        }

        user.setActive(active);
        return toAdminUserResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse createVerifier(CreateVerifierRequest request) {
        if (request == null
                || request.name() == null || request.name().isBlank()
                || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("Name, email, and password are required");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.contains("@") || !normalizedEmail.contains(".")) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        if (request.password().length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalStateException("An account with this email already exists");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        User savedUser = userRepository.save(user);

        UserRole verifierRole = new UserRole();
        verifierRole.setUser(savedUser);
        verifierRole.setRole(Role.NETWORK_VERIFIER);
        UserRole savedRole = userRoleRepository.save(verifierRole);
        savedUser.getUserRoles().add(savedRole);

        return toAdminUserResponse(savedUser);
    }

    private AdminUserResponse toAdminUserResponse(User user) {
        List<Role> roles = user.getUserRoles().stream()
                .map(userRole -> userRole.getRole())
                .toList();

        Role displayRole = roles.contains(Role.SUPPLIER)
                ? Role.SUPPLIER
                : Role.NETWORK_VERIFIER;
        var profile = displayRole == Role.SUPPLIER
                ? businessProfileRepository.findByUser_Id(user.getId()).orElse(null)
                : null;

        return new AdminUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                displayRole,
                roles,
                profile != null ? profile.getOrganizationName() : null,
                profile != null ? profile.getBusinessType() : null,
                profile != null ? profile.getServiceArea() : null,
                profile != null ? profile.getVerificationStatus() : null,
                user.isActive(),
                user.getCreatedAt()
        );
    }

    private boolean isManagedUser(User user) {
        List<Role> roles = user.getUserRoles().stream()
                .map(userRole -> userRole.getRole())
                .toList();
        return !roles.isEmpty()
                && roles.stream().allMatch(ALLOWED_ROLES::contains)
                && roles.stream().anyMatch(ALLOWED_ROLES::contains);
    }
}
