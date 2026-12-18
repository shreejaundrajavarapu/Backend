package com.reloop.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.reloop.entity.VerificationLog;
import java.util.List;

public interface VerificationLogRepository
        extends JpaRepository<VerificationLog, Long> {

    List<VerificationLog> findByBusinessProfile_Id(Long profileId);
}