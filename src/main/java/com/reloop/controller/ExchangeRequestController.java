
package com.reloop.controller;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.ExchangeRequest;
import com.reloop.service.ExchangeRequestService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/exchange-requests")
@RequiredArgsConstructor
public class ExchangeRequestController {

    private final ExchangeRequestService exchangeRequestService;

    @PostMapping
    public ResponseEntity<ExchangeRequest> createRequest(
            @RequestParam Long buyerId,
            @RequestParam Long listingId,
            @RequestParam BigDecimal requestedQty,
            @RequestParam(required = false) String proposedTerms) {

        ExchangeRequest request = exchangeRequestService.createRequest(
                buyerId, listingId, requestedQty, proposedTerms);

        return new ResponseEntity<>(request, HttpStatus.CREATED);
    }
}
