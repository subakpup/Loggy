package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.response.DecisionRecordResponseDto;
import com.c208.loggy.dto.response.IssueDetailResponse;
import com.c208.loggy.dto.response.IssueResponse;
import com.c208.loggy.dto.response.SubIssueResponse;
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

    @Test
    void getIssues_success() throws Exception {
        when(issueService.findByMeetingId(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/meetings/1/issues")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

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

    @Test
    void reopenIssue_success() throws Exception {
        doNothing().when(issueService).reopen(1L, 1L);

        mockMvc.perform(put("/api/v1/issues/1/reopen")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk());
    }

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
