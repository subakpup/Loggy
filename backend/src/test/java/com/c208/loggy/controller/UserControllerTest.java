package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.response.CursorResponse;
import com.c208.loggy.dto.response.UserProfileResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.dto.response.UserStatusResponseDto;
import com.c208.loggy.service.UserService;
import com.c208.loggy.type.UserStatus;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// User API tests: me profile, update profile, status change, search.
@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private SecurityUtil securityUtil;

    @BeforeEach
    void setup() {
        when(securityUtil.getCurrentUserIdOrThrow()).thenReturn(1L);
    }

    // 내 정보 조회: 정상 요청 성공
    @Test
    void getMyProfile_success() throws Exception {
        UserProfileResponse response = UserProfileResponse.builder()
                .id(1L)
                .email("user@test.com")
                .displayName("User1")
                .status(UserStatus.ONLINE)
                .build();
        when(userService.getMyProfile(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 내 정보 수정: 정상 요청 성공
    @Test
    void updateMyProfile_success() throws Exception {
        UserProfileResponse response = UserProfileResponse.builder()
                .id(1L)
                .email("user@test.com")
                .displayName("User2")
                .status(UserStatus.ONLINE)
                .build();
        when(userService.updateMyProfile(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("displayName", "User2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 내 정보 수정: displayName 공백/빈값이면 400 반환
    @Test
    void updateMyProfile_blankDisplayName_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("displayName", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 상태 변경: 정상 요청 성공
    @Test
    void changeStatus_success() throws Exception {
        when(userService.changeStatus(eq(1L), any()))
                .thenReturn(UserStatusResponseDto.of(UserStatus.MEETING));

        mockMvc.perform(put("/api/v1/users/me/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("status", "MEETING"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 상태 변경: status 값 누락이면 400 반환
    @Test
    void changeStatus_nullStatus_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("status", null);

        mockMvc.perform(put("/api/v1/users/me/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 사용자 검색: 정상 요청 성공
    @Test
    void searchUsers_success() throws Exception {
        CursorResponse<UserSearchResponse> response = CursorResponse.of(List.of(), false);
        when(userService.searchUsers(eq("kim"), eq(0L), eq(20))).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/search")
                        .param("q", "kim")
                        .param("lastId", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
