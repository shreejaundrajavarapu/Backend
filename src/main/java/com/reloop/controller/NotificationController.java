package com.reloop.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.reloop.dto.ApiDtos.NotificationResponse;
import com.reloop.security.CurrentUserService;
import com.reloop.service.ApiDtoMapper;
import com.reloop.service.NotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final ApiDtoMapper dtoMapper;

    @GetMapping("/my")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications() {
        Long userId = currentUserService.getCurrentUser().getId();
        List<NotificationResponse> notifications = notificationService.getUserNotifications(userId)
                .stream()
                .map(dtoMapper::toNotification)
                .toList();
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            @PathVariable Long userId) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        List<NotificationResponse> notifications = notificationService.getUserNotifications(effectiveUserId)
                .stream()
                .map(dtoMapper::toNotification)
                .toList();
        return ResponseEntity.ok(notifications);
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<String> markAsRead(
            @PathVariable Long notificationId,
            @RequestParam(required = false) Long userId) {

        Long effectiveUserId = currentUserService.resolveAndVerifyUserId(userId);

        notificationService.markAsRead(notificationId, effectiveUserId);

        return ResponseEntity.ok("Notification marked as read");
    }
}
