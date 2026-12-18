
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
public class ExchangeService {

    private final ExchangeRepository exchangeRepository;
    private final ExchangeRequestRepository requestRepository;
    private final ExchangeNegotiationRepository negotiationRepository;
    private final MaterialListingRepository listingRepository;

    // CREATE EXCHANGE AND RESERVE STOCK
    @Transactional
    public Exchange createExchange(Long userId, Long requestId) {

        ExchangeRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Exchange request not found"));

        Long buyerId = request.getBuyer().getId();

        Long supplierId = request.getMaterialListing()
                .getSupplier()
                .getUser()
                .getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new RuntimeException("You are not part of this request");
        }

        if (request.getStatus() != ExchangeRequestStatus.ACCEPTED) {
            throw new RuntimeException(
                    "Request must be accepted before creating an exchange");
        }

        if (exchangeRepository.findByExchangeRequest_Id(requestId).isPresent()) {
            throw new RuntimeException("Exchange already exists for this request");
        }

        Long listingId = request.getMaterialListing().getId();

        MaterialListing listing = listingRepository.findByIdWithLock(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found"));

        BigDecimal agreedQty = negotiationRepository
                .findTopByExchangeRequest_IdOrderByIdDesc(requestId)
                .map(ExchangeNegotiation::getProposedQuantity)
                .orElse(request.getRequestedQty());

        if (agreedQty == null
                || agreedQty.compareTo(BigDecimal.ZERO) <= 0
                || agreedQty.compareTo(listing.getAvailableQuantity()) > 0) {
            throw new RuntimeException("Insufficient available quantity");
        }

        BigDecimal remainingQty =
                listing.getAvailableQuantity().subtract(agreedQty);

        listing.setAvailableQuantity(remainingQty);

        if (remainingQty.compareTo(BigDecimal.ZERO) == 0) {
            listing.setStatus(ListingStatus.EXCHANGED);
        }

        listingRepository.save(listing);

        Exchange exchange = new Exchange();
        exchange.setExchangeRequest(request);
        exchange.setAgreedQty(agreedQty);
        exchange.setStatus(ExchangeStatus.SCHEDULED);

        return exchangeRepository.save(exchange);
    }

    // SCHEDULE COLLECTION
    @Transactional
    public Exchange scheduleExchange(
            Long userId,
            Long exchangeId,
            LocalDateTime pickupSlot) {

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest()
                .getBuyer().getId();

        Long supplierId = exchange.getExchangeRequest()
                .getMaterialListing()
                .getSupplier()
                .getUser()
                .getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new RuntimeException(
                    "You are not part of this exchange");
        }

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Exchange cannot be scheduled");
        }

        if (pickupSlot == null
                || !pickupSlot.isAfter(LocalDateTime.now())) {
            throw new RuntimeException(
                    "Pickup slot must be in the future");
        }

        exchange.setPickupSlot(pickupSlot);

        return exchangeRepository.save(exchange);
    }
}
