package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.response.DecisionRecordResponseDto;
import com.c208.loggy.dto.response.IssueDetailResponse;
import com.c208.loggy.dto.response.IssueResponse;
import com.c208.loggy.dto.response.SubIssueResponse;
import com.c208.loggy.service.DecisionStatusService;
import com.c208.loggy.service.IssueService;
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

// Issue API tests (ISSUE-01~08): create/list/detail/sub-issue/update/reopen/decision-record.
@WebMvcTest(IssueController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class IssueControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IssueService issueService;
    @MockitoBean
    private DecisionStatusService decisionStatusService;

    // 안건 생성: 정상 요청 성공
    @Test
    void createIssue_success() throws Exception {
        IssueResponse response = IssueResponse.builder()
                .id(1L)
                .name("Issue1")
                .status("OPEN")
                .build();
        when(issueService.create(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/meetings/1/issues")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Issue1", "detail", "Detail"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 안건 생성: 이름 공백/빈값이면 400 반환
    @Test
    void createIssue_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/meetings/1/issues")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "", "detail", "Detail"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 안건 목록 조회: 정상 요청 성공
    @Test
    void getIssues_success() throws Exception {
        when(issueService.findByMeetingId(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/meetings/1/issues")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 안건 상세 조회: 정상 요청 성공
    @Test
    void getIssue_success() throws Exception {
        IssueDetailResponse response = IssueDetailResponse.builder()
                .id(1L)
                .name("Issue1")
                .detail("Detail")
                .status("OPEN")
                .subIssues(List.of())
                .build();
        when(issueService.findById(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/issues/1")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 하위 안건 생성: 정상 요청 성공
    @Test
    void createSubIssue_success() throws Exception {
        SubIssueResponse response = SubIssueResponse.builder()
                .id(2L)
                .name("Sub1")
                .status("OPEN")
                .build();
        when(issueService.createSubIssue(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/issues/1/sub-issues")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Sub1", "detail", "Detail"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 하위 안건 생성: 이름 공백/빈값이면 400 반환
    @Test
    void createSubIssue_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/issues/1/sub-issues")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "", "detail", "Detail"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 안건 수정: 정상 요청 성공
    @Test
    void updateIssue_success() throws Exception {
        IssueDetailResponse response = IssueDetailResponse.builder()
                .id(1L)
                .name("Issue2")
                .detail("Detail2")
                .status("OPEN")
                .subIssues(List.of())
                .build();
        when(issueService.update(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/issues/1")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Issue2", "detail", "Detail2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 안건 수정: 이름 길이 초과이면 400 반환
    @Test
    void updateIssue_longName_returns400() throws Exception {
        String longName = "a".repeat(201);

        mockMvc.perform(put("/api/v1/issues/1")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", longName))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 안건 재오픈: 정상 요청 성공
    @Test
    void reopenIssue_success() throws Exception {
        doNothing().when(issueService).reopen(1L, 1L);

        mockMvc.perform(put("/api/v1/issues/1/reopen")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk());
    }

    // 결정문 조회: 정상 요청 성공
    @Test
    void getDecisionRecord_success() throws Exception {
        DecisionRecordResponseDto response = DecisionRecordResponseDto.builder()
                .id(1L)
                .issueName("Issue1")
                .build();
        when(issueService.getDecisionRecord(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/issues/1/decision-record")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
