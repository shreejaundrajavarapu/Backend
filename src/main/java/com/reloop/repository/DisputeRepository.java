package com.reloop.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.Dispute;
import com.reloop.entity.DisputeStatus;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {

    List<Dispute> findAllByOrderByIdDesc();

    List<Dispute> findByExchange_IdOrderByIdDesc(Long exchangeId);

    Optional<Dispute> findFirstByEvidenceUrl(String evidenceUrl);

    boolean existsByExchange_IdAndStatusIn(Long exchangeId, Collection<DisputeStatus> statuses);

    List<Dispute> findByExchange_ExchangeRequest_Buyer_IdOrExchange_ExchangeRequest_MaterialListing_Supplier_User_IdOrderByIdDesc(
            Long buyerId,
            Long supplierUserId);
}
