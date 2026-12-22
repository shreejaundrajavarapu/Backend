package com.reloop.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("Authentication required");
        }

        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
    }

    @Transactional(readOnly = true)
    public Long resolveAndVerifyUserId(Long requestedUserId) {
        User currentUser = getCurrentUser();
        if (requestedUserId != null && !requestedUserId.equals(currentUser.getId())) {
            throw new AccessDeniedException("You cannot act on behalf of another user");
        }
        return currentUser.getId();
    }

    public boolean hasRole(User user, Role role) {
        return user.getUserRoles().stream()
                .anyMatch(userRole -> userRole.getRole() == role);
    }

    public boolean isStaff(User user) {
        return hasRole(user, Role.ADMIN) || hasRole(user, Role.NETWORK_VERIFIER);
    }
}
