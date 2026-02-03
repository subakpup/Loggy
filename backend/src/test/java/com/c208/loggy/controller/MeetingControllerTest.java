package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.response.MeetingDetailResponse;
import com.c208.loggy.dto.response.MeetingResponse;
import com.c208.loggy.dto.response.MeetingStatusResponse;
import com.c208.loggy.service.MeetingService;
import com.c208.loggy.testsupport.TestAuth;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Meeting API tests (MEET-01~08): create/list/detail/join/start/end/status/members.
@WebMvcTest(MeetingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class MeetingControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MeetingService meetingService;

    // 회의 생성: 정상 요청 성공
    @Test
    void createMeeting_success() throws Exception {
        MeetingResponse response = MeetingResponse.builder()
                .id(1L)
                .ownerId(1L)
                .name("Meet1")
                .status("CREATED")
                .createdAt(LocalDateTime.now())
                .build();
        when(meetingService.create(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/teams/1/meetings")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Meet1", "participantIds", List.of(1, 2)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 생성: 이름 공백/빈값이면 400 반환
    @Test
    void createMeeting_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/teams/1/meetings")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "", "participantIds", List.of(1)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 회의 생성: 참여자 목록 비어있음이면 400 반환
    @Test
    void createMeeting_emptyParticipants_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/teams/1/meetings")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Meet1", "participantIds", List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 회의 목록 조회: 정상 요청 성공
    @Test
    void getMeetings_success() throws Exception {
        when(meetingService.findByTeamId(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/teams/1/meetings")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 상세 조회: 정상 요청 성공
    @Test
    void getMeeting_success() throws Exception {
        MeetingDetailResponse response = MeetingDetailResponse.builder()
                .id(1L)
                .ownerId(1L)
                .name("Meet1")
                .status("CREATED")
                .createdAt(LocalDateTime.now())
                .members(List.of())
                .build();
        when(meetingService.findById(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/meetings/1")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 입장: 정상 요청 성공
    @Test
    void joinMeeting_success() throws Exception {
        doNothing().when(meetingService).join(1L, 1L);

        mockMvc.perform(post("/api/v1/meetings/1/join")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 시작: 정상 요청 성공
    @Test
    void startMeeting_success() throws Exception {
        doNothing().when(meetingService).start(1L, 1L);

        mockMvc.perform(put("/api/v1/meetings/1/start")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk());
    }

    // 회의 종료: 정상 요청 성공
    @Test
    void endMeeting_success() throws Exception {
        MeetingResponse response = MeetingResponse.builder()
                .id(1L)
                .ownerId(1L)
                .name("Meet1")
                .status("FINISHED")
                .createdAt(LocalDateTime.now())
                .build();
        when(meetingService.end(1L, 1L)).thenReturn(response);

        mockMvc.perform(put("/api/v1/meetings/1/end")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 상태 조회: 정상 요청 성공
    @Test
    void getMeetingStatus_success() throws Exception {
        when(meetingService.getStatus(1L, 1L))
                .thenReturn(MeetingStatusResponse.builder()
                        .openIssues(1)
                        .inReviewIssues(0)
                        .closedIssues(2)
                        .build());

        mockMvc.perform(get("/api/v1/meetings/1/status")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의 멤버 조회: 정상 요청 성공
    @Test
    void getMembers_success() throws Exception {
        when(meetingService.getMembers(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/meetings/1/members")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
