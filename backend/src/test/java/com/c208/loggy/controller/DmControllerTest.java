package com.c208.loggy.controller;

import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.entity.dm.DmSession;
import com.c208.loggy.service.DmService;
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

    import static org.mockito.ArgumentMatchers.eq;
    import static org.mockito.ArgumentMatchers.isNull;
    import static org.mockito.Mockito.doNothing;
    import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// DM REST API tests (DM-01~04): create/get session, list, messages, read.
@WebMvcTest(DmController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class DmControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DmService dmService;

    // DM 세션 생성/조회: 정상 요청 성공
    @Test
    void createOrGetSession_success() throws Exception {
        DmSession session = DmSession.builder()
                .id(10L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmService.createOrGetSession(1L, 2L)).thenReturn(session);

        mockMvc.perform(post("/api/v1/dm")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("targetUserId", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // DM 세션 목록 조회: 정상 요청 성공
    @Test
    void getSessionList_success() throws Exception {
        when(dmService.getSessionList(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/dm")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // DM 메시지 조회: 정상 요청 성공
    @Test
    void getMessages_success() throws Exception {
        when(dmService.getMessages(eq(10L), eq(0), isNull(), eq(50), eq(1L))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/dm/10/messages")
                        .with(TestAuth.user(1L))
                        .param("lastSeq", "0")
                        .param("limit", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // DM 읽음 처리: 정상 요청 성공
    @Test
    void markAsRead_success() throws Exception {
        doNothing().when(dmService).markAsRead(10L, 1L);

        mockMvc.perform(put("/api/v1/dm/10/read")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
