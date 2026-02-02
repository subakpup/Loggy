package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification", description = "알림 관리 API - 담당: 임찬혁")
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 알림 목록 조회 API
     */
    @GetMapping
    @Operation(summary = "알림 목록 조회", description = "NOTI-08")
    public ResponseEntity<ApiResponseDto<Map<String, List<NotificationResponse>>>> getNotifications(
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("notifications", notificationService.findByUserId(userId, limit))));
    }

    /**
     * 알림 읽음 처리 API
     */
    @PutMapping("/{notificationId}/read")
    @Operation(summary = "알림 읽음 처리", description = "NOTI-09")
    public ResponseEntity<ApiResponseDto<NotificationReadResponse>> markAsRead(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                notificationService.markAsRead(notificationId, userId)));
    }

    /**
     * 알림 삭제 API
     */
    @DeleteMapping("/{notificationId}")
    @Operation(summary = "알림 삭제", description = "NOTI-10")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> delete(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        notificationService.delete(notificationId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "알림이 삭제되었습니다")));
    }

    /**
     * 전체 읽음 처리 API
     */
    @PutMapping("/read-all")
    @Operation(summary = "전체 읽음 처리", description = "NOTI-11")
    public ResponseEntity<ApiResponseDto<Map<String, Object>>> markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        int count = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("message", "모든 알림을 읽음 처리했습니다", "count", count)));
    }

    /**
     * 전체 알림 삭제 API
     */
    @DeleteMapping
    @Operation(summary = "전체 알림 삭제", description = "NOTI-12")
    public ResponseEntity<ApiResponseDto<Map<String, Object>>> deleteAll(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        int count = notificationService.deleteAll(userId);
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("message", "모든 알림이 삭제되었습니다", "count", count)));
    }

    /**
     * 미읽음 알림 수 조회 API
     */
    @GetMapping("/unread-count")
    @Operation(summary = "미읽음 알림 수", description = "NOTI-14")
    public ResponseEntity<ApiResponseDto<Map<String, Integer>>> getUnreadCount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        int count = notificationService.countUnread(userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("count", count)));
    }
}
