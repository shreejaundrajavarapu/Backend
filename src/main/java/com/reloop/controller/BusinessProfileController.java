package com.reloop.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.BusinessProfileResponse;
import com.reloop.dto.ApiDtos.GstinVerificationRequest;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.VerificationAction;
import com.reloop.entity.VerificationStatus;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.BusinessProfileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/business-profiles")
@RequiredArgsConstructor
public class BusinessProfileController {

    private final BusinessProfileService businessProfileService;
    private final BusinessProfileRepository businessProfileRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @GetMapping("/verified")
    public ResponseEntity<List<BusinessProfileResponse>> getVerifiedSuppliers() {
        List<BusinessProfileResponse> profiles =
                businessProfileRepository.findByVerificationStatus(VerificationStatus.VERIFIED)
                        .stream()
                        .map(dtoMapper::toBusinessProfile)
                        .toList();
        return ResponseEntity.ok(profiles);
    }

    @GetMapping("/me")
    public ResponseEntity<BusinessProfileResponse> getMyBusinessProfile() {
        Long userId = currentUserService.getCurrentUser().getId();
        BusinessProfile profile = businessProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new RuntimeException("Business profile not found"));
        return ResponseEntity.ok(dtoMapper.toBusinessProfile(profile));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{profileId}/review")
    public ResponseEntity<String> reviewSupplier(
            @PathVariable Long profileId,
            @RequestParam(required = false) Long adminId,
            @RequestParam VerificationAction action,
            @RequestParam(required = false) String notes) {

        Long effectiveAdminId = currentUserService.resolveAndVerifyUserId(adminId);

        businessProfileService.reviewSupplier(
                effectiveAdminId, profileId, action, notes);

        return ResponseEntity.ok(
                "Supplier profile reviewed successfully");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public ResponseEntity<List<BusinessProfileResponse>> getAllProfilesForAdmin() {
        List<BusinessProfileResponse> profiles = businessProfileRepository.findAll()
                .stream()
                .map(dtoMapper::toBusinessProfile)
                .toList();
        return ResponseEntity.ok(profiles);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{profileId}/gstin-verify")
    public ResponseEntity<BusinessProfileResponse> verifyGstin(
            @PathVariable Long profileId,
            @RequestBody GstinVerificationRequest request) {
        Long adminId = currentUserService.getCurrentUser().getId();
        BusinessProfile updated = businessProfileService.verifyGstin(
                adminId,
                profileId,
                request != null ? request.status() : null,
                request != null ? request.notes() : null);
        return ResponseEntity.ok(dtoMapper.toBusinessProfile(updated));
    }
}
