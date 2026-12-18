package com.reloop.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExchangeRequestService {

    private final ExchangeRequestRepository exchangeRequestRepository;
    private final MaterialListingRepository materialListingRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    @Transactional
    public ExchangeRequest createRequest(
            Long buyerId,
            Long listingId,
            BigDecimal requestedQty,
            String proposedTerms) {

        User buyer = userRepository.findById(buyerId)
                .orElseThrow(() ->
                    new RuntimeException("Buyer not found"));

        boolean isBuyer = userRoleRepository.findByUser_Id(buyerId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.BUYER);

        if (!isBuyer) {
            throw new RuntimeException("Only buyers can send requests");
        }

        MaterialListing listing = materialListingRepository.findById(listingId)
                .orElseThrow(() ->
                    new RuntimeException("Listing not found"));

        if (listing.getSupplier().getUser().getId().equals(buyerId)) {
        	throw new RuntimeException("Cannot request your own listing");
        }
       

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new RuntimeException("Listing is not active");
        }
        

        if (requestedQty == null ||
            requestedQty.compareTo(BigDecimal.ZERO) <= 0 ||
            requestedQty.compareTo(listing.getAvailableQuantity()) > 0) {
            throw new RuntimeException("Invalid requested quantity");
        }

        ExchangeRequest request = new ExchangeRequest();
        request.setMaterialListing(listing);
        request.setBuyer(buyer);
        request.setRequestedQty(requestedQty);
        request.setProposedTerms(proposedTerms);
        request.setStatus(ExchangeRequestStatus.PENDING);

        return exchangeRequestRepository.save(request);
    }
}