package com.c208.loggy.controller;

import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.service.NotificationService;
import com.c208.loggy.testsupport.TestAuth;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Notification API tests (NOTI-08~14): list/read/delete/read-all/delete-all/unread count.
@WebMvcTest(NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class NotificationControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    // 알림 목록 조회: 정상 요청 성공
    @Test
    void getNotifications_success() throws Exception {
        when(notificationService.findByUserId(1L, 20)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/notifications")
                        .with(TestAuth.user(1L))
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 알림 읽음 처리: 정상 요청 성공
    @Test
    void markAsRead_success() throws Exception {
        when(notificationService.markAsRead(10L, 1L))
                .thenReturn(NotificationReadResponse.builder()
                        .id(10L)
                        .isRead(true)
                        .readAt(LocalDateTime.now())
                        .build());

        mockMvc.perform(put("/api/v1/notifications/10/read")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 알림 삭제: 정상 요청 성공
    @Test
    void deleteNotification_success() throws Exception {
        doNothing().when(notificationService).delete(10L, 1L);

        mockMvc.perform(delete("/api/v1/notifications/10")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 알림 전체 읽음 처리: 정상 요청 성공
    @Test
    void markAllAsRead_success() throws Exception {
        when(notificationService.markAllAsRead(1L)).thenReturn(3);

        mockMvc.perform(put("/api/v1/notifications/read-all")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 알림 전체 삭제: 정상 요청 성공
    @Test
    void deleteAll_success() throws Exception {
        when(notificationService.deleteAll(1L)).thenReturn(5);

        mockMvc.perform(delete("/api/v1/notifications")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 미읽음 알림 개수 조회: 정상 요청 성공
    @Test
    void getUnreadCount_success() throws Exception {
        when(notificationService.countUnread(1L)).thenReturn(2);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
