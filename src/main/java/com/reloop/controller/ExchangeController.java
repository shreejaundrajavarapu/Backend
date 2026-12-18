
package com.reloop.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.entity.Exchange;
import com.reloop.service.ExchangeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/exchanges")
@RequiredArgsConstructor
public class ExchangeController {

    private final ExchangeService exchangeService;

    // CREATE EXCHANGE
    @PostMapping
    public ResponseEntity<Exchange> createExchange(
            @RequestParam Long userId,
            @RequestParam Long requestId) {

        Exchange exchange = exchangeService.createExchange(
                userId, requestId);

        return new ResponseEntity<>(exchange, HttpStatus.CREATED);
    }

    // SCHEDULE COLLECTION
    @PostMapping("/{id}/schedule")
    public ResponseEntity<Exchange> scheduleExchange(
            @PathVariable Long id,
            @RequestParam Long userId,
            @RequestBody Map<String, String> body) {

        LocalDateTime pickupSlot =
                LocalDateTime.parse(body.get("pickupSlot"));

        Exchange exchange = exchangeService.scheduleExchange(
                userId, id, pickupSlot);

        return ResponseEntity.ok(exchange);
    }
}
