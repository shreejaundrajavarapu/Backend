package com.reloop.service;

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
    public HandoverProof createProof(Long userId, Long exchangeId, String proofUrl) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exchange exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new RuntimeException("Exchange not found"));

        Long buyerId = exchange.getExchangeRequest().getBuyer().getId();
        Long supplierId = exchange.getExchangeRequest()
                .getMaterialListing().getSupplier().getId();

        if (!userId.equals(buyerId) && !userId.equals(supplierId)) {
            throw new RuntimeException("You are not part of this exchange");
        }

        if (exchange.getStatus() != ExchangeStatus.SCHEDULED) {
            throw new RuntimeException("Proof can only be added for scheduled exchanges");
        }

        if (proofRepository.findByExchange_Id(exchangeId).isPresent()) {
            throw new RuntimeException("Handover proof already exists");
        }

        HandoverProof proof = new HandoverProof();
        proof.setExchange(exchange);
        proof.setProofUrl(proofUrl);

        return proofRepository.save(proof);
    }
}