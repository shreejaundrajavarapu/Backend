package com.reloop.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.reloop.entity.BusinessProfile;
import com.reloop.entity.VerificationStatus;
import java.util.List;
import java.util.Optional;

public interface BusinessProfileRepository
        extends JpaRepository<BusinessProfile, Long> {
    Optional<BusinessProfile> findByUserId(Long userId);
    List<BusinessProfile> findByVerificationStatus(
        VerificationStatus status
    );
}