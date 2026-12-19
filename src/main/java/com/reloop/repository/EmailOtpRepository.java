package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import com.reloop.entity.EmailOtp;

@Repository
public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {

    List<EmailOtp> findByEmailAndIsUsedFalse(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM EmailOtp o
        WHERE o.email = :email
        AND o.isUsed = false
        ORDER BY o.createdAt DESC
    """)
    List<EmailOtp> findActiveOtpsForUpdate(
            @Param("email") String email
    );
}