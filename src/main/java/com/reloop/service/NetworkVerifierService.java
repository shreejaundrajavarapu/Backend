
package com.reloop.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.*;
import com.reloop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NetworkVerifierService {

    private final ListingFlagRepository listingFlagRepository;
    private final MaterialListingRepository materialListingRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final ExchangeRepository exchangeRepository;
    private final HandoverProofRepository proofRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final NotificationService notificationService;
    @Transactional
    public ListingFlag reviewFlag(
            Long verifierId,
            Long flagId,
            ListingFlagStatus decision,
            String notes) {

        User verifier = userRepository.findById(verifierId)
                .orElseThrow(() -> new RuntimeException("Verifier not found"));

        boolean isVerifier = userRoleRepository.findByUser_Id(verifierId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.NETWORK_VERIFIER);

        if (!isVerifier) {
            throw new RuntimeException("Only Network Verifiers can review flags");
        }

        ListingFlag flag = listingFlagRepository.findById(flagId)
                .orElseThrow(() -> new RuntimeException("Flag not found"));

        if (flag.getStatus() != ListingFlagStatus.PENDING) {
            throw new RuntimeException("Flag has already been reviewed");
        }

        if (decision != ListingFlagStatus.RESOLVED
                && decision != ListingFlagStatus.DISMISSED) {
            throw new IllegalArgumentException("Invalid review decision");
        }
        if (decision == ListingFlagStatus.RESOLVED && (notes == null || notes.isBlank())) {
            throw new IllegalArgumentException("Rejection reason is required when rejecting a flagged listing");
        }

        flag.setStatus(decision);
        flag.setReviewedBy(verifier);
        flag.setReviewedAt(LocalDateTime.now());
        flag.setResolutionNotes(notes);

        if (decision == ListingFlagStatus.DISMISSED) {
            flag.getMaterialListing().setStatus(ListingStatus.ACTIVE);
            materialListingRepository.save(flag.getMaterialListing());
        }

        ListingFlag savedFlag = listingFlagRepository.save(flag);
        notificationService.sendNotification(
                flag.getReporter().getId(),
                "Listing report reviewed",
                "Your report for listing #"
                        + flag.getMaterialListing().getId()
                        + " was " + decision.name().toLowerCase() + ".");
        return savedFlag;
    }

    @Transactional
    public BusinessProfile reviewSupplier(
            Long verifierId,
            Long profileId,
            VerificationStatus decision,
            String notes) {

        User verifier = userRepository.findById(verifierId)
                .orElseThrow(() ->
                        new RuntimeException("Verifier not found"));

        boolean isVerifier = userRoleRepository
                .findByUser_Id(verifierId)
                .stream()
                .anyMatch(role ->
                        role.getRole() == Role.NETWORK_VERIFIER);

        if (!isVerifier) {
            throw new RuntimeException(
                    "Only Network Verifiers can approve suppliers");
        }

        BusinessProfile profile = businessProfileRepository
                .findById(profileId)
                .orElseThrow(() ->
                        new RuntimeException("Supplier profile not found"));

        if (profile.getVerificationStatus()
                != VerificationStatus.PENDING) {
            throw new RuntimeException(
                    "Supplier has already been reviewed");
        }

        if (decision != VerificationStatus.VERIFIED
                && decision != VerificationStatus.REJECTED) {
            throw new IllegalArgumentException("Invalid decision");
        }
        if (decision == VerificationStatus.REJECTED && (notes == null || notes.isBlank())) {
            throw new IllegalArgumentException("Rejection reason is required");
        }

        profile.setVerificationStatus(decision);
        profile.setVerificationNotes(notes);
        profile.setVerifiedBy(verifier);

        BusinessProfile savedProfile = businessProfileRepository.save(profile);
        notificationService.sendNotification(
                profile.getUser().getId(),
                decision == VerificationStatus.VERIFIED
                        ? "Supplier profile approved"
                        : "Supplier profile rejected",
                decision == VerificationStatus.VERIFIED
                        ? "Your supplier profile has been approved."
                        : "Your supplier profile was rejected. Check your account for review notes.");
        return savedProfile;
    }
    @Transactional
    public Exchange verifyCompletedExchange(
            Long verifierId,
            Long exchangeId) {

        User verifier = userRepository.findById(verifierId)
                .orElseThrow(() ->
                        new RuntimeException("Verifier not found"));

        boolean isVerifier = userRoleRepository
                .findByUser_Id(verifierId)
                .stream()
                .anyMatch(role ->
                        role.getRole() == Role.NETWORK_VERIFIER);

        if (!isVerifier) {
            throw new RuntimeException(
                    "Only Network Verifiers can verify exchanges");
        }

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() ->
                        new RuntimeException("Exchange not found"));

        if (exchange.getStatus() != ExchangeStatus.HANDED_OVER) {
            throw new RuntimeException(
                    "Exchange must be handed over before verification");
        }

        HandoverProof proof = proofRepository
                .findByExchange_Id(exchangeId)
                .orElseThrow(() ->
                        new RuntimeException("Handover proof not found"));

        if (!Boolean.TRUE.equals(proof.getBuyerConfirmed())
                || !Boolean.TRUE.equals(proof.getSupplierConfirmed())) {
            throw new RuntimeException(
                    "Both parties must confirm handover first");
        }

        if (proof.getBuyerQty() == null
                || proof.getSupplierQty() == null
                || proof.getBuyerQty().compareTo(
                        proof.getSupplierQty()) != 0) {
            throw new RuntimeException(
                    "Handover quantities do not match");
        }

        proof.setReviewedBy(verifier);
        proof.setReviewedAt(LocalDateTime.now());

        exchange.setStatus(ExchangeStatus.COMPLETED);
        exchange.setCompletedAt(LocalDateTime.now());

        proofRepository.save(proof);

        Exchange savedExchange = exchangeRepository.save(exchange);
        ExchangeRequest request = exchange.getExchangeRequest();
        notificationService.sendNotification(
                request.getBuyer().getId(),
                "Exchange verified",
                "Exchange #" + exchangeId + " has been verified.");
        notificationService.sendNotification(
                request.getMaterialListing().getSupplier().getUser().getId(),
                "Exchange verified",
                "Exchange #" + exchangeId + " has been verified.");
        return savedExchange;
    }
}