
package com.reloop.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MaterialListingService {

    private final MaterialListingRepository materialListingRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final UserRepository userRepository;

    @Transactional
    public MaterialListing createListing(
            MaterialListing listing, Long supplierId) {

        if (listing == null) {
            throw new IllegalArgumentException("Listing details are required");
        }

        if (listing.getQuantity() == null ||
                listing.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        if (listing.getUnitPrice() == null ||
                listing.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Unit price must be greater than zero");
        }

        User supplier = userRepository.findById(supplierId)
                .orElseThrow(() ->
                        new RuntimeException("Supplier not found"));

        boolean isSupplier = supplier.getUserRoles().stream()
                .anyMatch(role -> role.getRole() == Role.SUPPLIER);

        if (!isSupplier) {
            throw new RuntimeException(
                    "Only suppliers can create listings");
        }

        BusinessProfile profile =
                businessProfileRepository.findByUser_Id(supplierId)
                .orElseThrow(() ->
                        new RuntimeException("Business profile not found"));

        if (profile.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new RuntimeException(
                    "Supplier must be verified before adding listings");
        }

        listing.setSupplier(profile);

        // Initially, all listed quantity is available.
        listing.setAvailableQuantity(listing.getQuantity());

        listing.setStatus(ListingStatus.ACTIVE);

        return materialListingRepository.save(listing);
    }
}
