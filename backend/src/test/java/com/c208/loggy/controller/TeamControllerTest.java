package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.response.PageResponse;
import com.c208.loggy.dto.response.TeamDetailResponse;
import com.c208.loggy.dto.response.TeamInviteResponse;
import com.c208.loggy.dto.response.TeamListResponse;
import com.c208.loggy.dto.response.TeamMemberResponse;
import com.c208.loggy.dto.response.TeamResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.service.TeamService;
import com.c208.loggy.testsupport.TestAuth;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Team API tests (TEAM-01~11): create/list/detail/update/delete/invite/members/leader.
@WebMvcTest(TeamController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TeamControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TeamService teamService;
    @MockitoBean
    private SecurityUtil securityUtil;

    @BeforeEach
    void setUp() {
        when(securityUtil.getCurrentUserIdOrThrow()).thenReturn(1L);
    }

    // 팀 생성: 정상 요청 성공
    @Test
    void createTeam_success() throws Exception {
        TeamResponse response = TeamResponse.builder()
                .id(1L)
                .name("Team1")
                .createdAt(LocalDateTime.now())
                .build();
        when(teamService.createTeam(eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/teams")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Team1"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 생성: 이름 공백/빈값이면 400 반환
    @Test
    void createTeam_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/teams")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 팀 목록 조회: 정상 요청 성공
    @Test
    void getMyTeams_success() throws Exception {
        when(teamService.getMyTeams(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/teams")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 상세 조회: 정상 요청 성공
    @Test
    void getTeamDetail_success() throws Exception {
        TeamDetailResponse response = TeamDetailResponse.builder()
                .id(1L)
                .name("Team1")
                .leaderId(1L)
                .createdAt(LocalDateTime.now())
                .members(List.of())
                .build();
        when(teamService.getTeamDetail(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/teams/1")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 정보 수정: 정상 요청 성공
    @Test
    void updateTeam_success() throws Exception {
        TeamResponse response = TeamResponse.builder()
                .id(1L)
                .name("Team2")
                .createdAt(LocalDateTime.now())
                .build();
        when(teamService.updateTeam(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/teams/1")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Team2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 정보 수정: 이름 공백/빈값이면 400 반환
    @Test
    void updateTeam_blankName_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/teams/1")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 팀 삭제: 정상 요청 성공
    @Test
    void deleteTeam_success() throws Exception {
        doNothing().when(teamService).deleteTeam(1L, 1L);

        mockMvc.perform(delete("/api/v1/teams/1")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 내 사용자 검색: 정상 요청 성공
    @Test
    void searchUsers_success() throws Exception {
        PageResponse<UserSearchResponse> response = PageResponse.<UserSearchResponse>builder()
                .content(List.of())
                .page(0)
                .size(10)
                .totalElements(0)
                .totalPages(0)
                .hasNext(false)
                .build();
        when(teamService.searchUsers(eq(1L), eq(1L), eq("kim"), any()))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/teams/1/users/search")
                        .with(TestAuth.user(1L))
                        .param("keyword", "kim")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀원 초대: 정상 요청 성공
    @Test
    void inviteMember_success() throws Exception {
        TeamInviteResponse response = TeamInviteResponse.builder()
                .id(1L)
                .teamId(1L)
                .teamName("Team1")
                .inviterUserId(1L)
                .targetUserId(2L)
                .status("PENDING")
                .build();
        when(teamService.inviteMember(eq(1L), eq(1L), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/teams/1/invites")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("targetUserId", 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀원 초대: 대상 ID 누락이면 400 반환
    @Test
    void inviteMember_nullTarget_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("targetUserId", null);

        mockMvc.perform(post("/api/v1/teams/1/invites")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 팀 초대 목록 조회: 정상 요청 성공
    @Test
    void getTeamInvites_success() throws Exception {
        when(teamService.getTeamInvites(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/teams/1/invites")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 받은 팀 초대 조회: 정상 요청 성공
    @Test
    void getReceivedInvites_success() throws Exception {
        when(teamService.getReceivedInvites(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/teams/invites/received")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 초대 응답: 수락 시 정상 처리
    @Test
    void respondToInvite_accept_success() throws Exception {
        doNothing().when(teamService).respondToInvite(eq(10L), eq(1L), any());

        mockMvc.perform(put("/api/v1/teams/invites/10")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("accept", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 초대 응답: accept 값 누락이면 400 반환
    @Test
    void respondToInvite_nullAccept_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("accept", null);

        mockMvc.perform(put("/api/v1/teams/invites/10")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 팀 초대 취소: 정상 요청 성공
    @Test
    void cancelInvite_success() throws Exception {
        doNothing().when(teamService).cancelInvite(1L, 10L, 1L);

        mockMvc.perform(delete("/api/v1/teams/1/invites/10")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀원 목록 조회: 정상 요청 성공
    @Test
    void getTeamMembers_success() throws Exception {
        when(teamService.getTeamMembers(1L, 1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/teams/1/members")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀원 추방: 정상 요청 성공
    @Test
    void removeMember_success() throws Exception {
        doNothing().when(teamService).removeMember(1L, 1L, 2L);

        mockMvc.perform(delete("/api/v1/teams/1/members/2")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 탈퇴: 정상 요청 성공
    @Test
    void leaveTeam_success() throws Exception {
        doNothing().when(teamService).leaveTeam(1L, 1L);

        mockMvc.perform(delete("/api/v1/teams/1/members/me")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 리더 위임: 정상 요청 성공
    @Test
    void delegateLeader_success() throws Exception {
        doNothing().when(teamService).delegateLeader(eq(1L), eq(1L), any());

        mockMvc.perform(put("/api/v1/teams/1/leader")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("newLeaderId", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 팀 리더 위임: ID 누락이면 400 반환
    @Test
    void delegateLeader_nullId_returns400() throws Exception {
        java.util.Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("newLeaderId", null);

        mockMvc.perform(put("/api/v1/teams/1/leader")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }
}
