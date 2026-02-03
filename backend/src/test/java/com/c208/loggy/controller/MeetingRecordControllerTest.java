package com.c208.loggy.controller;

import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.MeetingRecords;
import com.c208.loggy.service.MeetingRecordService;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Meeting record API tests (MM-01~08): draft/get/save.
@WebMvcTest(MeetingRecordController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class MeetingRecordControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MeetingRecordService meetingRecordService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void setAuth(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(userId), "N/A"));
    }

    // 회의록 초안 조회: 정상 요청 성공
    @Test
    void getDraft_success() throws Exception {
        setAuth(1L);
        when(meetingRecordService.getDraft(1L, 1L)).thenReturn(MeetingRecordDraftResponse.builder().build());

        mockMvc.perform(get("/api/v1/meeting-records/1/draft"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의록 조회: 정상 요청 성공
    @Test
    void getMeetingRecord_success() throws Exception {
        setAuth(1L);
        when(meetingRecordService.getMeetingRecords(1L, 1L)).thenReturn(new MeetingRecords());

        mockMvc.perform(get("/api/v1/meeting-records/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회의록 저장: 정상 요청 성공
    @Test
    void saveMeetingRecord_success() throws Exception {
        setAuth(1L);
        when(meetingRecordService.saveMeetingRecords(eq(1L), any(MeetingRecordRequest.class), eq(1L)))
                .thenReturn(new MeetingRecords());

        mockMvc.perform(post("/api/v1/meeting-records/1/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"draft\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
