package com.reloop.service;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExchangeNegotiationService {

    private final ExchangeNegotiationRepository negotiationRepository;
    private final ExchangeRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final NotificationService notificationService;

    @Transactional
    public ExchangeNegotiation createNegotiation(
            Long userId,
            Long requestId,
            BigDecimal proposedQuantity,
            String proposedTerms) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ExchangeRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Exchange request not found"));

        boolean isBuyerOrSupplier = userRoleRepository.findByUser_Id(userId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.BUYER
                        || role.getRole() == Role.SUPPLIER);

        if (!isBuyerOrSupplier) {
            throw new RuntimeException("Only buyers and suppliers can negotiate");
        }
        
        Long buyerId = request.getBuyer().getId();
        Long supplierId = request.getMaterialListing()
                .getSupplier().getUser().getId();
        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new RuntimeException("You are not part of this request");
        }

        if (request.getStatus() != ExchangeRequestStatus.PENDING
                && request.getStatus() != ExchangeRequestStatus.COUNTERED) {
            throw new RuntimeException("Negotiation is not allowed for this request");
        }

        if (proposedQuantity == null
                || proposedQuantity.compareTo(BigDecimal.ZERO) <= 0
                || proposedQuantity.compareTo(
                        request.getMaterialListing().getAvailableQuantity()) > 0) {
            throw new RuntimeException("Invalid proposed quantity");
        }

        ExchangeNegotiation negotiation = new ExchangeNegotiation();
        Optional<ExchangeNegotiation> lastNegotiation =
                negotiationRepository
                        .findTopByExchangeRequest_IdOrderByIdDesc(requestId);

        if (lastNegotiation.isPresent()
                && lastNegotiation.get().getProposedBy().getId().equals(userId)) {
            throw new RuntimeException(
                    "Wait for the other party to respond before making another offer");
        }
        
        negotiation.setExchangeRequest(request);
        negotiation.setProposedBy(user);
        negotiation.setProposedQuantity(proposedQuantity);
        negotiation.setProposedTerms(proposedTerms);

        request.setStatus(ExchangeRequestStatus.COUNTERED);
        requestRepository.save(request);

        ExchangeNegotiation savedNegotiation = negotiationRepository.save(negotiation);
        Long recipientId = userId.equals(buyerId) ? supplierId : buyerId;
        notificationService.sendNotification(
                recipientId,
                "New counter-offer",
                "A new offer was submitted for request #" + requestId
                        + " at quantity " + proposedQuantity.toPlainString() + ".");
        return savedNegotiation;
    }
}