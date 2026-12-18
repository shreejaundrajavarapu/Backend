
package com.reloop.service;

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

        return materialListingRepository.save(listing);
    }
}
