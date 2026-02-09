package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
@Tag(name = "Team", description = "팀 관리 API")
public class TeamController {

    private final TeamService teamService;
    private final SecurityUtil securityUtil;

    private Long getCurrentUserId() {
        return securityUtil.getCurrentUserIdOrThrow();
    }

    @PostMapping
    @Operation(summary = "팀 생성")
    public ResponseEntity<ApiResponseDto<TeamResponse>> createTeam(
            @RequestBody @Valid TeamCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        TeamResponse response = teamService.createTeam(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDto.success(response));
    }

    @GetMapping
    @Operation(summary = "팀 목록 조회")
    public ResponseEntity<ApiResponseDto<List<TeamListResponse>>> getMyTeams(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        List<TeamListResponse> response = teamService.getMyTeams(userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @GetMapping("/{teamId}")
    @Operation(summary = "팀 상세 조회")
    public ResponseEntity<ApiResponseDto<TeamDetailResponse>> getTeamDetail(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        TeamDetailResponse response = teamService.getTeamDetail(teamId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @DeleteMapping("/{teamId}")
    @Operation(summary = "팀 삭제")
    public ResponseEntity<ApiResponseDto<Void>> deleteTeam(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        teamService.deleteTeam(teamId, userId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("팀이 삭제되었습니다."));
    }

    @GetMapping("/{teamId}/users/search")
    @Operation(summary = "사용자 검색")
    public ResponseEntity<ApiResponseDto<PageResponse<UserSearchResponse>>> searchUsers(
            @PathVariable Long teamId,
            @RequestParam String keyword,
            @PageableDefault(size = 10) Pageable pageable,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        PageResponse<UserSearchResponse> response = teamService.searchUsers(teamId, userId, keyword, pageable);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @PostMapping("/{teamId}/invites")
    @Operation(summary = "팀원 초대")
    public ResponseEntity<ApiResponseDto<TeamInviteResponse>> inviteMember(
            @PathVariable Long teamId,
            @RequestBody @Valid TeamInviteRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        TeamInviteResponse response = teamService.inviteMember(teamId, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDto.success(response));
    }

    @GetMapping("/{teamId}/invites")
    @Operation(summary = "팀의 대기 중인 초대 목록 조회")
    public ResponseEntity<ApiResponseDto<List<TeamInviteResponse>>> getTeamInvites(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        List<TeamInviteResponse> response = teamService.getTeamInvites(teamId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @PutMapping("/invites/{inviteId}")
    @Operation(summary = "초대 응답")
    public ResponseEntity<ApiResponseDto<Void>> respondToInvite(
            @PathVariable Long inviteId,
            @RequestBody @Valid InviteResponseRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        teamService.respondToInvite(inviteId, userId, request);
        String message = request.getAccept() ? "초대를 수락했습니다." : "초대를 거절했습니다.";
        return ResponseEntity.ok(ApiResponseDto.successMsg(message));
    }

    @DeleteMapping("/{teamId}/invites/{inviteId}")
    @Operation(summary = "초대 취소")
    public ResponseEntity<ApiResponseDto<Void>> cancelInvite(
            @PathVariable Long teamId,
            @PathVariable Long inviteId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        teamService.cancelInvite(teamId, inviteId, userId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("초대가 취소되었습니다."));
    }

    @GetMapping("/{teamId}/members")
    @Operation(summary = "팀원 목록 조회")
    public ResponseEntity<ApiResponseDto<List<TeamMemberResponse>>> getTeamMembers(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        List<TeamMemberResponse> response = teamService.getTeamMembers(teamId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    @Operation(summary = "팀원 추방")
    public ResponseEntity<ApiResponseDto<Void>> removeMember(
            @PathVariable Long teamId,
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long currentUserId = userDetails.getUser().getId();
        teamService.removeMember(teamId, currentUserId, userId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("팀원이 추방되었습니다."));
    }

    @DeleteMapping("/{teamId}/members/me")
    @Operation(summary = "팀 나가기")
    public ResponseEntity<ApiResponseDto<Void>> leaveTeam(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        teamService.leaveTeam(teamId, userId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("팀에서 나갔습니다."));
    }

    @PutMapping("/{teamId}/leader")
    @Operation(summary = "리더 위임")
    public ResponseEntity<ApiResponseDto<Void>> delegateLeader(
            @PathVariable Long teamId,
            @RequestBody @Valid LeaderDelegateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        teamService.delegateLeader(teamId, userId, request);
        return ResponseEntity.ok(ApiResponseDto.successMsg("리더가 위임되었습니다."));
    }

    @GetMapping("/invites/received")
    @Operation(summary = "받은 초대 목록 조회")
    public ResponseEntity<ApiResponseDto<List<TeamInviteResponse>>> getReceivedInvites(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        List<TeamInviteResponse> response = teamService.getReceivedInvites(userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    @PutMapping("/{teamId}")
    @Operation(summary = "팀 정보 수정")
    public ResponseEntity<ApiResponseDto<TeamResponse>> updateTeam(
            @PathVariable Long teamId,
            @RequestBody @Valid TeamUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        TeamResponse response = teamService.updateTeam(teamId, userId, request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }
}
