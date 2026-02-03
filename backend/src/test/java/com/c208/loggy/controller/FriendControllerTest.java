package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.response.FriendListResponse;
import com.c208.loggy.dto.response.FriendRequestResponse;
import com.c208.loggy.service.FriendService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Friend API tests (SOCIAL-01~04): request/respond/cancel/list/delete.
@WebMvcTest(FriendController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class FriendControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FriendService friendService;

    @MockitoBean
    private SecurityUtil securityUtil;

    @BeforeEach
    void setup() {
        when(securityUtil.getCurrentUserIdOrThrow()).thenReturn(1L);
    }

    // 친구 요청 전송: 정상 요청 성공
    @Test
    void sendFriendRequest_success() throws Exception {
        FriendRequestResponse response = FriendRequestResponse.builder()
                .senderId(1L)
                .receiverId(2L)
                .status("PENDING")
                .build();
        when(friendService.sendRequest(eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/friends/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("targetUserId", 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 친구 요청 전송: 대상 ID 누락이면 400 반환
    @Test
    void sendFriendRequest_nullTarget_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("targetUserId", null);

        mockMvc.perform(post("/api/v1/friends/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 친구 요청 응답: 수락 시 정상 처리
    @Test
    void respondFriendRequest_accept_success() throws Exception {
        doNothing().when(friendService).respondRequest(eq(1L), eq(2L), any());

        mockMvc.perform(put("/api/v1/friends/requests/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("accept", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 친구 요청 응답: accept 값 누락이면 400 반환
    @Test
    void respondFriendRequest_nullAccept_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("accept", null);

        mockMvc.perform(put("/api/v1/friends/requests/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 친구 요청 취소: 정상 요청 성공
    @Test
    void cancelFriendRequest_success() throws Exception {
        doNothing().when(friendService).cancelRequest(1L, 2L);

        mockMvc.perform(delete("/api/v1/friends/requests/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 받은 친구 요청 조회: 정상 요청 성공
    @Test
    void getReceivedRequests_success() throws Exception {
        when(friendService.getReceivedRequests(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/friends/requests/received"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 보낸 친구 요청 조회: 정상 요청 성공
    @Test
    void getSentRequests_success() throws Exception {
        when(friendService.getSentRequests(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/friends/requests/sent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 친구 목록 조회: 정상 요청 성공
    @Test
    void getFriends_success() throws Exception {
        when(friendService.getFriends(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/friends"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 친구 삭제: 정상 요청 성공
    @Test
    void deleteFriend_success() throws Exception {
        doNothing().when(friendService).deleteFriend(1L, 2L);

        mockMvc.perform(delete("/api/v1/friends/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
