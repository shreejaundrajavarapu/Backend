package com.reloop.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.ExchangeResponse;
import com.reloop.entity.Exchange;
import com.reloop.entity.User;
import com.reloop.repository.ExchangeRepository;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.ExchangeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/exchanges")
@RequiredArgsConstructor
public class ExchangeController {

    private final ExchangeService exchangeService;
    private final ExchangeRepository exchangeRepository;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    // CREATE EXCHANGE
    @PostMapping
    public ResponseEntity<ExchangeResponse> createExchange(
            @RequestParam(required = false) Long userId,
            @RequestParam Long requestId) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        Exchange exchange = exchangeService.createExchange(
                effectiveUserId, requestId);

        return new ResponseEntity<>(dtoMapper.toExchange(exchange), HttpStatus.CREATED);
    }

    @GetMapping("/my")
    public ResponseEntity<List<ExchangeResponse>> getMyExchanges() {
        Long userId = currentUserService.getCurrentUser().getId();
        List<ExchangeResponse> exchanges =
                exchangeRepository
                        .findByExchangeRequest_Buyer_IdOrExchangeRequest_MaterialListing_Supplier_User_IdOrderByIdDesc(
                                userId, userId)
                        .stream()
                        .map(dtoMapper::toExchange)
                        .toList();

        return ResponseEntity.ok(exchanges);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExchangeResponse> getExchangeById(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        Exchange exchange = exchangeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierUserId = exchange.getExchangeRequest().getMaterialListing().getSupplier().getUser().getId();
        if (!currentUser.getId().equals(buyerId)
                && !currentUser.getId().equals(supplierUserId)
                && !currentUserService.isStaff(currentUser)) {
            throw new AccessDeniedException("You are not part of this exchange");
        }

        return ResponseEntity.ok(dtoMapper.toExchange(exchange));
    }

    // SCHEDULE COLLECTION
    @PostMapping("/{id}/schedule")
    public ResponseEntity<ExchangeResponse> scheduleExchange(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId,
            @RequestBody Map<String, String> body) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        String pickupSlotRaw = body != null ? body.get("pickupSlot") : null;
        if (pickupSlotRaw == null || pickupSlotRaw.isBlank()) {
            throw new IllegalArgumentException("pickupSlot is required");
        }

        LocalDateTime pickupSlot = LocalDateTime.parse(pickupSlotRaw);

        Exchange exchange = exchangeService.scheduleExchange(
                effectiveUserId, id, pickupSlot);

        return ResponseEntity.ok(dtoMapper.toExchange(exchange));
    }

    @PostMapping("/{id}/schedule/confirm")
    public ResponseEntity<ExchangeResponse> confirmSchedule(@PathVariable Long id) {
        Long userId = currentUserService.getCurrentUser().getId();
        return ResponseEntity.ok(dtoMapper.toExchange(exchangeService.confirmSchedule(userId, id)));
    }

    @PostMapping("/{id}/schedule/reschedule")
    public ResponseEntity<ExchangeResponse> requestReschedule(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = currentUserService.getCurrentUser().getId();
        String pickupSlotRaw = body != null ? body.get("pickupSlot") : null;
        if (pickupSlotRaw == null || pickupSlotRaw.isBlank()) {
            throw new IllegalArgumentException("pickupSlot is required");
        }
        LocalDateTime newSlot = LocalDateTime.parse(pickupSlotRaw);
        return ResponseEntity.ok(dtoMapper.toExchange(exchangeService.requestReschedule(userId, id, newSlot)));
    }

    @PostMapping("/{id}/schedule/reschedule/approve")
    public ResponseEntity<ExchangeResponse> approveReschedule(@PathVariable Long id) {
        Long userId = currentUserService.getCurrentUser().getId();
        return ResponseEntity.ok(dtoMapper.toExchange(exchangeService.approveReschedule(userId, id)));
    }
}
