package com.reloop.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.ExchangeRequestResponse;
import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.User;
import com.reloop.repository.ExchangeRequestRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.ExchangeRequestService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/exchange-requests")
@RequiredArgsConstructor
public class ExchangeRequestController {

    private final ExchangeRequestService exchangeRequestService;
    private final ExchangeRequestRepository exchangeRequestRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @PostMapping
    public ResponseEntity<ExchangeRequestResponse> createRequest(
            @RequestParam(required = false) Long buyerId,
            @RequestParam Long listingId,
            @RequestParam BigDecimal requestedQty,
            @RequestParam(required = false) String proposedTerms) {

        Long effectiveBuyerId = currentUserService.resolveAndVerifyUserId(buyerId);

        ExchangeRequest request = exchangeRequestService.createRequest(
                effectiveBuyerId, listingId, requestedQty, proposedTerms);

        return new ResponseEntity<>(dtoMapper.toExchangeRequest(request), HttpStatus.CREATED);
    }

    @GetMapping("/my")
    public ResponseEntity<List<ExchangeRequestResponse>> getMyRequests() {
        Long userId = currentUserService.getCurrentUser().getId();
        List<ExchangeRequestResponse> requests =
                exchangeRequestRepository
                        .findByBuyer_IdOrMaterialListing_Supplier_User_IdOrderByIdDesc(userId, userId)
                        .stream()
                        .map(dtoMapper::toExchangeRequest)
                        .toList();

        return ResponseEntity.ok(requests);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExchangeRequestResponse> getRequestById(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        ExchangeRequest request = exchangeRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exchange request not found"));

        Long buyerId = request.getBuyer().getId();
        Long supplierUserId = request.getMaterialListing().getSupplier().getUser().getId();
        if (!currentUser.getId().equals(buyerId)
                && !currentUser.getId().equals(supplierUserId)
                && !currentUserService.isStaff(currentUser)) {
            throw new AccessDeniedException("You are not part of this request");
        }

        return ResponseEntity.ok(dtoMapper.toExchangeRequest(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ExchangeRequestResponse> respondToRequest(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId,
            @RequestBody Map<String, String> body) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);
        String action = body != null ? body.get("action") : null;

        ExchangeRequest request = exchangeRequestService.respondToRequest(
                effectiveUserId, id, action);

        return ResponseEntity.ok(dtoMapper.toExchangeRequest(request));
    }
}
