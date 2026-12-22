
package com.reloop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.security.access.AccessDeniedException;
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
            throw new AccessDeniedException(
                    "You are not part of this exchange");
        }

        if (exchange.isScheduleLocked()) {
            throw new IllegalStateException(
                    "Collection date is confirmed and locked by both parties. Use the controlled rescheduling workflow.");
        }

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Exchange cannot be scheduled");
        }

        if (pickupSlot == null
                || !pickupSlot.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Pickup slot must be in the future");
        }

        exchange.setPickupSlot(pickupSlot);
        if (userId.equals(buyerId)) {
            exchange.setBuyerScheduleConfirmed(true);
            exchange.setSupplierScheduleConfirmed(false);
        } else {
            exchange.setSupplierScheduleConfirmed(true);
            exchange.setBuyerScheduleConfirmed(false);
        }

        return exchangeRepository.save(exchange);
    }

    @Transactional
    public Exchange confirmSchedule(Long userId, Long exchangeId) {
        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierId = exchange.getExchangeRequest().getMaterialListing()
                .getSupplier().getUser().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new AccessDeniedException("You are not part of this exchange");
        }

        if (exchange.getPickupSlot() == null) {
            throw new IllegalStateException("Propose a collection date before confirming");
        }

        if (exchange.isScheduleLocked()) {
            return exchange;
        }

        if (userId.equals(buyerId)) {
            exchange.setBuyerScheduleConfirmed(true);
        } else {
            exchange.setSupplierScheduleConfirmed(true);
        }

        if (exchange.isBuyerScheduleConfirmed() && exchange.isSupplierScheduleConfirmed()) {
            exchange.setScheduleLocked(true);
        }

        return exchangeRepository.save(exchange);
    }

    @Transactional
    public Exchange requestReschedule(Long userId, Long exchangeId, LocalDateTime newPickupSlot) {
        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierId = exchange.getExchangeRequest().getMaterialListing()
                .getSupplier().getUser().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new AccessDeniedException("You are not part of this exchange");
        }

        if (!exchange.isScheduleLocked()) {
            throw new IllegalStateException("Schedule is not locked yet; edit the date directly");
        }

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new IllegalStateException("Rescheduling is only allowed before handover");
        }

        if (newPickupSlot == null || !newPickupSlot.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Proposed reschedule date must be in the future");
        }

        exchange.setRescheduleRequestedBy(userId);
        exchange.setRescheduleProposedSlot(newPickupSlot);
        return exchangeRepository.save(exchange);
    }

    @Transactional
    public Exchange approveReschedule(Long userId, Long exchangeId) {
        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierId = exchange.getExchangeRequest().getMaterialListing()
                .getSupplier().getUser().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new AccessDeniedException("You are not part of this exchange");
        }

        if (exchange.getRescheduleRequestedBy() == null || exchange.getRescheduleProposedSlot() == null) {
            throw new IllegalStateException("No pending reschedule request exists");
        }

        if (exchange.getRescheduleRequestedBy().equals(userId)) {
            throw new IllegalStateException("The other party must approve the reschedule request");
        }

        exchange.setPickupSlot(exchange.getRescheduleProposedSlot());
        exchange.setRescheduleRequestedBy(null);
        exchange.setRescheduleProposedSlot(null);
        exchange.setBuyerScheduleConfirmed(true);
        exchange.setSupplierScheduleConfirmed(true);
        exchange.setScheduleLocked(true);

        return exchangeRepository.save(exchange);
    }
}
