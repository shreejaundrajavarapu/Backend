package com.reloop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.HandoverProof;

public interface HandoverProofRepository
        extends JpaRepository<HandoverProof, Long> {

    Optional<HandoverProof> findByExchange_Id(Long exchangeId);

    Optional<HandoverProof> findFirstByProofUrlOrBuyerProofUrlOrSupplierProofUrl(
            String proofUrl,
            String buyerProofUrl,
            String supplierProofUrl);
}