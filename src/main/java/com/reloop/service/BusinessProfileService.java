package com.reloop.service;

import java.time.LocalDateTime;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BusinessProfileService {

    private final BusinessProfileRepository businessProfileRepository;
    private final VerificationLogRepository verificationLogRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public BusinessProfile reviewSupplier(
            Long adminId,
            Long profileId,
            VerificationAction action,
            String notes) {

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        boolean isAdmin = userRoleRepository.findByUser_Id(adminId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.ADMIN);

        if (!isAdmin) {
            throw new RuntimeException("Only Admin can verify supplier profiles");
        }

        BusinessProfile profile = businessProfileRepository.findById(profileId)
                .orElseThrow(() -> new RuntimeException("Business profile not found"));

        if (profile.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new RuntimeException("Profile has already been reviewed");
        }

        if (action == VerificationAction.APPROVED) {
            profile.setVerificationStatus(VerificationStatus.VERIFIED);
        } else if (action == VerificationAction.REJECTED) {
            if (notes == null || notes.isBlank()) {
                throw new IllegalArgumentException("Rejection reason is required");
            }
            profile.setVerificationStatus(VerificationStatus.REJECTED);
        } else {
            throw new IllegalArgumentException("Invalid verification action");
        }

        profile.setVerifiedBy(admin);
        profile.setVerificationNotes(notes);

        VerificationLog log = new VerificationLog();
        log.setBusinessProfile(profile);
        log.setAdmin(admin);
        log.setAction(action);
        log.setNotes(notes);

        verificationLogRepository.save(log);

        BusinessProfile savedProfile = businessProfileRepository.save(profile);
        notificationService.sendNotification(
                profile.getUser().getId(),
                action == VerificationAction.APPROVED
                        ? "Supplier profile approved"
                        : "Supplier profile rejected",
                action == VerificationAction.APPROVED
                        ? "Your supplier profile has been approved."
                        : "Your supplier profile was rejected. Reason: " + notes.trim());
        return savedProfile;
    }

    @Transactional
    public BusinessProfile verifyGstin(
            Long adminId,
            Long profileId,
            GstinVerificationStatus status,
            String notes) {

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found"));

        boolean isAdmin = userRoleRepository.findByUser_Id(adminId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.ADMIN);
        if (!isAdmin) {
            throw new AccessDeniedException("Only Admin can verify supplier GSTIN");
        }

        if (status != GstinVerificationStatus.VALID && status != GstinVerificationStatus.INVALID) {
            throw new IllegalArgumentException("GSTIN verification status must be VALID or INVALID");
        }

        if (status == GstinVerificationStatus.INVALID && (notes == null || notes.isBlank())) {
            throw new IllegalArgumentException("A reason is required when marking GSTIN as INVALID");
        }

        BusinessProfile profile = businessProfileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("Business profile not found"));

        if (profile.getGstin() == null || profile.getGstin().isBlank()) {
            throw new IllegalStateException("Supplier has not registered a GSTIN");
        }

        profile.setGstinVerificationStatus(status);
        profile.setGstinVerificationNotes(notes != null ? notes.trim() : null);
        profile.setGstinVerifiedBy(admin);
        profile.setGstinVerifiedAt(LocalDateTime.now());

        BusinessProfile saved = businessProfileRepository.save(profile);
        notificationService.sendNotification(
                profile.getUser().getId(),
                "GSTIN verification updated: " + status.name(),
                status == GstinVerificationStatus.VALID
                        ? "Your GSTIN (" + profile.getGstin() + ") was marked VALID by an Admin."
                        : "Your GSTIN (" + profile.getGstin() + ") was marked INVALID by an Admin. Reason: " + notes.trim());

        return saved;
    }
}