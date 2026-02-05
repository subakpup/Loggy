package com.c208.loggy.controller;

import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.service.ChatService;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Chat REST API tests (MSG-01/03): history, send message, invalid scope enum -> 400.
@WebMvcTest(ChatController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ChatControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ChatService chatService;
    @MockitoBean
    private SecurityUtil securityUtil;

    // 채팅 내역 조회: 정상 요청 성공
    @Test
    void getChatHistory_success() throws Exception {
        when(chatService.getChatHistory(ChatScopeType.ISSUE, 1L, 0L, null, 20))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/chats")
                        .param("scopeType", "ISSUE")
                        .param("scopeId", "1")
                        .param("lastSeq", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 채팅 내역 조회: 잘못된 scopeType enum이면 400 반환
    @Test
    void getChatHistory_invalidScopeType_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/chats")
                        .param("scopeType", "INVALID")
                        .param("scopeId", "1"))
                .andExpect(status().isBadRequest());
    }

    // 채팅 메시지 전송: 정상 요청 성공
    @Test
    void sendMessage_success() throws Exception {
        ChatMessageDto saved = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("hello")
                .chatType(ChatType.QUESTION)
                .refChatId(null)
                .build();
        when(chatService.sendMessage(any(ChatMessageDto.class))).thenReturn(saved);
        when(securityUtil.getCurrentUserIdOrThrow()).thenReturn(1L);

        ChatMessageDto request = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("hello")
                .chatType(ChatType.QUESTION)
                .build();

        mockMvc.perform(post("/api/v1/chats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
