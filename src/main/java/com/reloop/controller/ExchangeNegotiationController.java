package com.reloop.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.ExchangeNegotiationResponse;
import com.reloop.entity.ExchangeNegotiation;
import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.User;
import com.reloop.repository.ExchangeNegotiationRepository;
import com.reloop.repository.ExchangeRequestRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.ExchangeNegotiationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/negotiations")
@RequiredArgsConstructor
public class ExchangeNegotiationController {

    private final ExchangeNegotiationService negotiationService;
    private final ExchangeNegotiationRepository negotiationRepository;
    private final ExchangeRequestRepository requestRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PostMapping
    public ResponseEntity<ExchangeNegotiationResponse> createNegotiation(
            @RequestParam(required = false) Long userId,
            @RequestParam Long requestId,
            @RequestParam BigDecimal proposedQuantity,
            @RequestParam(required = false) String proposedTerms) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        ExchangeNegotiation negotiation =
                negotiationService.createNegotiation(
                        effectiveUserId,
                        requestId,
                        proposedQuantity,
                        proposedTerms
                );

        return new ResponseEntity<>(
                dtoMapper.toNegotiation(negotiation), HttpStatus.CREATED);
    }

    @GetMapping("/request/{requestId}")
    public ResponseEntity<List<ExchangeNegotiationResponse>> getNegotiationsByRequest(
            @PathVariable Long requestId) {

        User currentUser = currentUserService.getCurrentUser();
        ExchangeRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Exchange request not found"));

        Long buyerId = request.getBuyer().getId();
        Long supplierUserId = request.getMaterialListing().getSupplier().getUser().getId();
        if (!currentUser.getId().equals(buyerId)
                && !currentUser.getId().equals(supplierUserId)
                && !currentUserService.isStaff(currentUser)) {
            throw new AccessDeniedException("You are not part of this request");
        }

        List<ExchangeNegotiationResponse> list =
                negotiationRepository.findByExchangeRequest_IdOrderByIdAsc(requestId)
                        .stream()
                        .map(dtoMapper::toNegotiation)
                        .toList();

        return ResponseEntity.ok(list);
    }
}
