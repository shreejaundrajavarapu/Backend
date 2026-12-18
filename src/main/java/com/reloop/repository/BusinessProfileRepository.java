package com.reloop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.BusinessProfile;
import com.reloop.entity.VerificationStatus;

public interface BusinessProfileRepository
        extends JpaRepository<BusinessProfile, Long> {

    Optional<BusinessProfile> findByUser_Id(Long userId);

    List<BusinessProfile> findByVerificationStatus(
            VerificationStatus status
    );
}