
package com.reloop.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ListingFlagService {

    private final ListingFlagRepository listingFlagRepository;
    private final MaterialListingRepository materialListingRepository;
    private final UserRepository userRepository;

    // Report a listing
    @Transactional
    public ListingFlag reportListing(
            Long userId,
            Long listingId,
            String reason) {

        User reporter = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        MaterialListing listing = materialListingRepository.findById(listingId)
                .orElseThrow(() ->
                        new RuntimeException("Listing not found"));

        if (reason == null || reason.isBlank()) {
            throw new RuntimeException("Report reason is required");
        }

        ListingFlag flag = new ListingFlag();

        flag.setMaterialListing(listing);
        flag.setReporter(reporter);
        flag.setReason(reason.trim());
        flag.setStatus(ListingFlagStatus.PENDING);

        listing.setStatus(ListingStatus.FLAGGED);
        materialListingRepository.save(listing);

        return listingFlagRepository.save(flag);
    }

    // Network Verifier reviews a listing flag

@Transactional
public ListingFlag reviewFlag(
        Long verifierId,
        Long flagId,
        ListingFlagStatus status,
        String resolutionNotes) {

    User verifier = userRepository.findById(verifierId)
            .orElseThrow(() ->
                    new RuntimeException("Verifier not found"));

    boolean isVerifier = verifier.getUserRoles().stream()
            .anyMatch(role ->
                    role.getRole() == Role.NETWORK_VERIFIER);

    if (!isVerifier) {
        throw new RuntimeException(
                "Only Network Verifier can review flags");
    }

    ListingFlag flag = listingFlagRepository.findById(flagId)
            .orElseThrow(() ->
                    new RuntimeException("Flag not found"));

    if (flag.getStatus() != ListingFlagStatus.PENDING) {
        throw new RuntimeException("Flag already reviewed");
    }

    if (status == null || status == ListingFlagStatus.PENDING) {
        throw new RuntimeException("Invalid review status");
    }

    flag.setStatus(status);
    flag.setReviewedBy(verifier);
    flag.setReviewedAt(LocalDateTime.now());
    flag.setResolutionNotes(resolutionNotes);

    MaterialListing listing = flag.getMaterialListing();

    if (status == ListingFlagStatus.DISMISSED) {
        listing.setStatus(ListingStatus.ACTIVE);
        materialListingRepository.save(listing);
    }

    return listingFlagRepository.save(flag);
}

}
