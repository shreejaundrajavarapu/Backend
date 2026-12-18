package com.reloop.service;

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
            profile.setVerificationStatus(VerificationStatus.REJECTED);
        } else {
            throw new RuntimeException("Invalid verification action");
        }

        profile.setVerifiedBy(admin);
        profile.setVerificationNotes(notes);

        VerificationLog log = new VerificationLog();
        log.setBusinessProfile(profile);
        log.setAdmin(admin);
        log.setAction(action);
        log.setNotes(notes);

        verificationLogRepository.save(log);

        return businessProfileRepository.save(profile);
    }
}