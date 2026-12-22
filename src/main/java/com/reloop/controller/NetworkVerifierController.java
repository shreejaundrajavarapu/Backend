package com.reloop.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.BusinessProfileResponse;
import com.reloop.dto.ApiDtos.ExchangeResponse;
import com.reloop.dto.ApiDtos.ListingFlagResponse;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.Exchange;
import com.reloop.entity.ListingFlag;
import com.reloop.entity.ListingFlagStatus;
import com.reloop.entity.VerificationStatus;
import com.reloop.repository.BusinessProfileRepository;
import com.reloop.repository.ExchangeRepository;
import com.reloop.repository.ListingFlagRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.NetworkVerifierService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/verifier")
@RequiredArgsConstructor
public class NetworkVerifierController {

    private final NetworkVerifierService networkVerifierService;
    private final ListingFlagRepository listingFlagRepository;
    private final BusinessProfileRepository businessProfileRepository;
    private final ExchangeRepository exchangeRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PreAuthorize("hasAnyRole('NETWORK_VERIFIER', 'ADMIN')")
    @GetMapping("/flags")
    public ResponseEntity<List<ListingFlagResponse>> getAllFlags() {
        List<ListingFlagResponse> flags = listingFlagRepository.findAll()
                .stream()
                .map(dtoMapper::toListingFlag)
                .toList();
        return ResponseEntity.ok(flags);
    }

    @PreAuthorize("hasAnyRole('NETWORK_VERIFIER', 'ADMIN')")
    @GetMapping("/suppliers")
    public ResponseEntity<List<BusinessProfileResponse>> getAllSuppliers() {
        List<BusinessProfileResponse> suppliers = businessProfileRepository.findAll()
                .stream()
                .map(dtoMapper::toBusinessProfile)
                .toList();
        return ResponseEntity.ok(suppliers);
    }

    @PreAuthorize("hasAnyRole('NETWORK_VERIFIER', 'ADMIN')")
    @GetMapping("/exchanges")
    public ResponseEntity<List<ExchangeResponse>> getAllExchanges() {
        List<ExchangeResponse> exchanges = exchangeRepository.findAll()
                .stream()
                .map(dtoMapper::toExchange)
                .toList();
        return ResponseEntity.ok(exchanges);
    }

    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @PatchMapping("/flags/{flagId}/review")
    public ResponseEntity<ListingFlagResponse> reviewFlag(
            @PathVariable Long flagId,
            @RequestParam(required = false) Long verifierId,
            @RequestParam ListingFlagStatus decision,
            @RequestParam(required = false) String notes) {

        Long effectiveVerifierId = currentUserService.resolveAndVerifyUserId(verifierId);

        ListingFlag flag = networkVerifierService.reviewFlag(
                effectiveVerifierId, flagId, decision, notes);

        return ResponseEntity.ok(dtoMapper.toListingFlag(flag));
    }

    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @PatchMapping("/suppliers/{profileId}/review")
    public ResponseEntity<BusinessProfileResponse> reviewSupplier(
            @PathVariable Long profileId,
            @RequestParam(required = false) Long verifierId,
            @RequestParam VerificationStatus decision,
            @RequestParam(required = false) String notes) {

        Long effectiveVerifierId = currentUserService.resolveAndVerifyUserId(verifierId);

        BusinessProfile profile =
                networkVerifierService.reviewSupplier(
                        effectiveVerifierId, profileId, decision, notes);

        return ResponseEntity.ok(dtoMapper.toBusinessProfile(profile));
    }

    @PreAuthorize("hasRole('NETWORK_VERIFIER')")
    @PatchMapping("/exchanges/{exchangeId}/verify")
    public ResponseEntity<ExchangeResponse> verifyExchange(
            @PathVariable Long exchangeId,
            @RequestParam(required = false) Long verifierId) {

        Long effectiveVerifierId = currentUserService.resolveAndVerifyUserId(verifierId);

        Exchange exchange =
                networkVerifierService.verifyCompletedExchange(
                        effectiveVerifierId, exchangeId);

        return ResponseEntity.ok(dtoMapper.toExchange(exchange));
    }
}
