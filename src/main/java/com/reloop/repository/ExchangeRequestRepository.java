package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.reloop.entity.ExchangeRequest;
import com.reloop.entity.ExchangeRequestStatus;

public interface ExchangeRequestRepository
        extends JpaRepository<ExchangeRequest, Long> {

    List<ExchangeRequest> findByBuyer_Id(Long buyerId);

    List<ExchangeRequest> findByMaterialListing_Supplier_Id(Long supplierId);

    List<ExchangeRequest> findByBuyer_IdOrMaterialListing_Supplier_User_IdOrderByIdDesc(
            Long buyerId, Long supplierUserId);

    List<ExchangeRequest> findByStatus(ExchangeRequestStatus status);

    @Query("""
        SELECT r.materialListing.category, SUM(r.requestedQty)
        FROM ExchangeRequest r
        GROUP BY r.materialListing.category
        """)
    List<Object[]> getTotalRequestedQuantityByCategory();
}