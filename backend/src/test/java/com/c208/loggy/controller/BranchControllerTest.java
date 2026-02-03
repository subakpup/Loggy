package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.response.BranchDetailResponse;
import com.c208.loggy.dto.response.BranchResponse;
import com.c208.loggy.service.BranchService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Branch API controller tests (BRANCH-01~05): create, list, detail, join.
@WebMvcTest(BranchController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class BranchControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BranchService branchService;

    // 브랜치 생성: 정상 요청 성공
    @Test
    void createBranch_success() throws Exception {
        BranchResponse response = BranchResponse.builder()
                .id(1L)
                .name("Branch1")
                .status("OPEN")
                .createdAt(LocalDateTime.now())
                .build();
        when(branchService.create(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/issues/1/branches")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Branch1"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 브랜치 생성: 이름 공백/빈값이면 400 반환
    @Test
    void createBranch_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/issues/1/branches")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 브랜치 목록 조회: 정상 요청 성공
    @Test
    void getBranches_success() throws Exception {
        when(branchService.findByIssueId(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/issues/1/branches")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 브랜치 상세 조회: 정상 요청 성공
    @Test
    void getBranch_success() throws Exception {
        BranchDetailResponse response = BranchDetailResponse.builder()
                .id(1L)
                .issueId(1L)
                .name("Branch1")
                .status("OPEN")
                .createdAt(LocalDateTime.now())
                .commitCount(0)
                .build();
        when(branchService.findById(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/branches/1")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 브랜치 참여: 정상 요청 성공
    @Test
    void joinBranch_success() throws Exception {
        doNothing().when(branchService).join(1L, 1L);

        mockMvc.perform(post("/api/v1/branches/1/join")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
