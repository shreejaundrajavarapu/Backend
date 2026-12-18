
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
public class HandoverProofService {

    private final HandoverProofRepository proofRepository;
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;

    @Transactional
    public HandoverProof createProof(
            Long userId,
            Long exchangeId,
            String proofUrl) {

        userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        validateParticipant(userId, exchange);

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Proof can only be added for scheduled exchanges");
        }

        if (proofUrl == null || proofUrl.isBlank()) {
            throw new RuntimeException("Proof URL is required");
        }

        if (proofRepository.findByExchange_Id(exchangeId).isPresent()) {
            throw new RuntimeException("Handover proof already exists");
        }

        HandoverProof proof = new HandoverProof();
        proof.setExchange(exchange);
        proof.setProofUrl(proofUrl.trim());
        proof.setSupplierConfirmed(false);
        proof.setBuyerConfirmed(false);

        return proofRepository.save(proof);
    }

    @Transactional
    public HandoverProof confirmHandover(
            Long userId,
            Long exchangeId,
            BigDecimal actualQuantity) {

        userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        validateParticipant(userId, exchange);

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Only scheduled exchanges can be confirmed");
        }

        if (actualQuantity == null ||
                actualQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Invalid handover quantity");
        }

        HandoverProof proof = proofRepository.findByExchange_Id(exchangeId)
                .orElseThrow(() -> new RuntimeException(
                        "Handover proof not found. Create proof first"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();

        if (userId.equals(buyerId)) {

            if (Boolean.TRUE.equals(proof.getBuyerConfirmed())) {
                throw new RuntimeException(
                        "Buyer has already confirmed");
            }

            proof.setBuyerQty(actualQuantity);
            proof.setBuyerConfirmed(true);

        } else {

            if (Boolean.TRUE.equals(proof.getSupplierConfirmed())) {
                throw new RuntimeException(
                        "Supplier has already confirmed");
            }

            proof.setSupplierQty(actualQuantity);
            proof.setSupplierConfirmed(true);
        }

        if (Boolean.TRUE.equals(proof.getBuyerConfirmed()) &&
                Boolean.TRUE.equals(proof.getSupplierConfirmed())) {

            proof.setConfirmedAt(LocalDateTime.now());

            if (proof.getBuyerQty().compareTo(
                    proof.getSupplierQty()) == 0) {

                // Wait for Network Verifier approval
                exchange.setStatus(ExchangeStatus.HANDED_OVER);

            } else {

                exchange.setStatus(ExchangeStatus.DISPUTED);

                proof.setDiscrepancyNotes(
                        "Supplier quantity and buyer quantity do not match");
            }

            exchangeRepository.save(exchange);
        }

        return proofRepository.save(proof);
    }

    private void validateParticipant(Long userId, Exchange exchange) {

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
    }
}
