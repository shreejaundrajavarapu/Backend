package com.reloop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.reloop.entity.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByUser_Id(Long userId);

    List<Notification> findByUser_IdOrderByIdDesc(Long userId);

    List<Notification> findByUser_IdAndIsReadFalse(Long userId);
}