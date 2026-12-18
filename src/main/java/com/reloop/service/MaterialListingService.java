package com.reloop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.BusinessProfile;
import com.reloop.entity.MaterialListing;
import com.reloop.entity.VerificationStatus;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.repository.MaterialListingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MaterialListingService {

    private final MaterialListingRepository materialListingRepository;
    private final BusinessProfileRepository businessProfileRepository;

    @Transactional
    public MaterialListing createListing(
            MaterialListing listing, Long supplierId) {

        BusinessProfile profile =
                businessProfileRepository.findByUser_Id(supplierId)
                .orElseThrow(() ->
                    new RuntimeException("Business profile not found"));

        if (profile.getVerificationStatus()
                != VerificationStatus.VERIFIED) {
            throw new RuntimeException(
                "Supplier must be verified before adding listings"
            );
        }

        listing.setSupplier(profile);

        return materialListingRepository.save(listing);
    }
}