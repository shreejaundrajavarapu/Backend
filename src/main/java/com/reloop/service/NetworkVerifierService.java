package com.reloop.service;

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

        if (decision != ListingFlagStatus.RESOLVED
                && decision != ListingFlagStatus.DISMISSED) {
            throw new RuntimeException("Invalid review decision");
        }

        flag.setStatus(decision);
        flag.setReviewedBy(verifier);
        flag.setResolutionNotes(notes);

        if (decision == ListingFlagStatus.DISMISSED) {
            flag.getMaterialListing().setStatus(ListingStatus.ACTIVE);
            materialListingRepository.save(flag.getMaterialListing());
        }

        return listingFlagRepository.save(flag);
    }

    @Transactional
    public Exchange verifyCompletedExchange(Long verifierId, Long exchangeId) {

        boolean isVerifier = userRoleRepository.findByUser_Id(verifierId)
                .stream()
                .anyMatch(role -> role.getRole() == Role.NETWORK_VERIFIER);

        if (!isVerifier) {
            throw new RuntimeException("Only Network Verifiers can verify exchanges");
        }

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        if (exchange.getStatus() != ExchangeStatus.HANDED_OVER) {
            throw new RuntimeException("Exchange must be handed over before verification");
        }

        exchange.setStatus(ExchangeStatus.COMPLETED);

        return exchangeRepository.save(exchange);
    }
}