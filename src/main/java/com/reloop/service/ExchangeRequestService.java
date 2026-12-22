
package com.reloop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
    private final ExchangeNegotiationRepository negotiationRepository;
    private final NotificationService notificationService;

    @Transactional
    public ExchangeRequest createRequest(
            Long buyerId,
            Long listingId,
            BigDecimal requestedQty,
            String proposedTerms) {

        User buyer = userRepository.findById(buyerId)
                .orElseThrow(() -> new RuntimeException("Buyer not found"));

        boolean isBuyer = userRoleRepository.findByUser_Id(buyerId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.BUYER);

        if (!isBuyer) {
            throw new RuntimeException("Only buyers can send requests");
        }

        MaterialListing listing = materialListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found"));

        if (listing.getSupplier().getUser().getId().equals(buyerId)) {
            throw new RuntimeException("Cannot request your own listing");
        }

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new RuntimeException("Listing is not active");
        }

        if (requestedQty == null
                || requestedQty.compareTo(BigDecimal.ZERO) <= 0
                || requestedQty.compareTo(listing.getAvailableQuantity()) > 0) {
            throw new RuntimeException("Invalid requested quantity");
        }

        ExchangeRequest request = new ExchangeRequest();
        request.setMaterialListing(listing);
        request.setBuyer(buyer);
        request.setRequestedQty(requestedQty);
        request.setProposedTerms(proposedTerms);
        request.setStatus(ExchangeRequestStatus.PENDING);

        ExchangeRequest savedRequest = exchangeRequestRepository.save(request);
        notificationService.sendNotification(
                listing.getSupplier().getUser().getId(),
                "New material request",
                "A buyer submitted request #" + savedRequest.getId()
                        + " for your " + listing.getCategory() + " listing.");
        return savedRequest;
    }

  

@Transactional
public ExchangeRequest respondToRequest(
        Long userId,
        Long requestId,
        String action) {

    ExchangeRequest request = exchangeRequestRepository.findById(requestId)
            .orElseThrow(() ->
                    new RuntimeException("Exchange request not found"));

    Long buyerId = request.getBuyer().getId();

    Long supplierId = request.getMaterialListing()
            .getSupplier().getUser().getId();

    boolean isBuyer = userId.equals(buyerId);
    boolean isSupplier = userId.equals(supplierId);

    if (!isBuyer && !isSupplier) {
        throw new RuntimeException("You are not part of this request");
    }

    if (request.getStatus() != ExchangeRequestStatus.PENDING
            && request.getStatus() != ExchangeRequestStatus.COUNTERED) {
        throw new RuntimeException("Request cannot be responded to");
    }

    String response = action == null ? "" : action.trim().toUpperCase();

    if (!response.equals("ACCEPT") && !response.equals("REJECT")) {
        throw new RuntimeException("Action must be ACCEPT or REJECT");
    }

    var latestNegotiation = negotiationRepository
            .findTopByExchangeRequest_IdOrderByIdDesc(requestId);

    if (latestNegotiation.isPresent()) {

        Long proposerId = latestNegotiation.get().getProposedBy().getId();

        if (userId.equals(proposerId)) {
            throw new RuntimeException("You cannot respond to your own offer");
        }

    } else if (!isSupplier) {
        throw new RuntimeException(
                "Only the supplier can respond to the original request");
    }

    if (response.equals("ACCEPT")) {
        request.setStatus(ExchangeRequestStatus.ACCEPTED);
    } else {
        request.setStatus(ExchangeRequestStatus.REJECTED);
    }

    request.setRespondedAt(LocalDateTime.now());

    ExchangeRequest savedRequest = exchangeRequestRepository.save(request);
    Long recipientId = isBuyer ? supplierId : buyerId;
    notificationService.sendNotification(
            recipientId,
            "Material request " + response.toLowerCase(),
            "Request #" + requestId + " was " + response.toLowerCase() + ".");
    return savedRequest;
}

}
