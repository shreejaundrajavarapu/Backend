package com.reloop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.reloop.dto.ApiDtos.AdminUserResponse;
import com.reloop.dto.ApiDtos.AdminUserStatusRequest;
import com.reloop.dto.ApiDtos.CreateVerifierRequest;
import com.reloop.service.AdminUserService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> getManagedUsers() {
        return ResponseEntity.ok(adminUserService.getManagedUsers());
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<AdminUserResponse> setUserStatus(
            @PathVariable Long userId,
            @RequestBody AdminUserStatusRequest request) {
        return ResponseEntity.ok(
                adminUserService.setUserActive(userId, request.active()));
    }

    @PostMapping("/verifiers")
    public ResponseEntity<AdminUserResponse> createVerifier(
            @RequestBody CreateVerifierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUserService.createVerifier(request));
    }
}
