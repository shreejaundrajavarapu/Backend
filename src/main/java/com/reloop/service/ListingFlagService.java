package com.reloop.service;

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

    @Transactional
    public ListingFlag reportListing(
            Long userId,
            Long listingId,
            String reason) {

        User reporter = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        MaterialListing listing = materialListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found"));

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
}