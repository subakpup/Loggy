# Meeting/Issue/Branch 연동 구현 계획 (JWT/Team/User)

## 작성자: 임찬혁
## 범위: Meeting, Issue, Branch (타 도메인 코드 수정 금지)
## 상태: ✅ 구현 완료 (2026-01-30)

---

## 목적
현재 Meeting/Issue/Branch에 남아있는 하드코딩/미연동 지점을 제거하고, JWT 인증 및 Team/User 데이터와의 연동을 완료한다.

---

## 적용 대상(현 상태)
- **userId 하드코딩**: 컨트롤러에서 `getCurrentUserId()`가 `1L` 반환
- **displayName/status 하드코딩**: 서비스 응답에서 "User{id}", "ONLINE" 고정
- **팀/회의 멤버십 검증 누락**: Meeting/Issue 생성·조회 시 권한 검증 부족
- **회의 상태 요약 미연동**: `MeetingService.getStatus()`가 0 고정

---

## 예상 작업 순서
1. 인터페이스 시그니처 변경 (MeetingService, IssueService, BranchService)
2. 컨트롤러 @AuthenticationPrincipal 적용 + userId 연동
3. 서비스 구현 변경 (User displayName/status, 멤버십 검증, MeetingStatusResponse)

---

## 1) 인터페이스 시그니처 변경

### MeetingService.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;

import java.util.List;

public interface MeetingService {
    MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request);
    List<MeetingListResponse> findByTeamId(Long teamId, Long userId);
    MeetingDetailResponse findById(Long meetingId, Long userId);
    void join(Long meetingId, Long userId);
    void start(Long meetingId, Long userId);
    MeetingResponse end(Long meetingId, Long userId);
    MeetingStatusResponse getStatus(Long meetingId, Long userId);
    List<MeetingMemberResponse> getMembers(Long meetingId, Long userId);
}
```

### IssueService.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;

import java.util.List;

public interface IssueService {
    DecisionRecordResponseDto getDecisionRecord(Long issueId, Long userId);
    IssueResponse create(Long meetingId, Long userId, IssueCreateRequest request);
    List<IssueListResponse> findByMeetingId(Long meetingId, Long userId);
    IssueDetailResponse findById(Long issueId, Long userId);
    SubIssueResponse createSubIssue(Long issueId, Long userId, SubIssueCreateRequest request);
    IssueDetailResponse update(Long issueId, Long userId, IssueUpdateRequest request);
    void reopen(Long issueId, Long userId);
}
```

### BranchService.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;

import java.util.List;

public interface BranchService {
    BranchResponse create(Long issueId, Long userId, BranchCreateRequest request);
    List<BranchListResponse> findByIssueId(Long issueId, Long userId);
    BranchDetailResponse findById(Long branchId, Long userId);
    void join(Long branchId, Long userId);
    void accept(Long branchId);
    void reject(Long branchId);
}
```

### 수정 파일
- `backend/src/main/java/com/c208/loggy/service/MeetingService.java`
- `backend/src/main/java/com/c208/loggy/service/IssueService.java`
- `backend/src/main/java/com/c208/loggy/service/BranchService.java`

---

## 2) 컨트롤러 변경 (JWT userId 연동)

### MeetingController.java (전체 교체)
```java
package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Meeting", description = "회의 관리 API - 담당: 임찬혁")
public class MeetingController {

    private final MeetingService meetingService;

    /**
     * 회의 생성 API: 팀 기준으로 회의와 멤버를 생성한다.
     */
    @PostMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 생성", description = "MEET-01")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> createMeeting(
            @PathVariable Long teamId,
            @RequestBody @Valid MeetingCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(meetingService.create(teamId, userId, request)));
    }

    /**
     * 회의 목록 조회 API: 팀에 속한 회의를 최신순으로 반환한다.
     */
    @GetMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 목록 조회", description = "MEET-03")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingListResponse>>>> getMeetings(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("meetings", meetingService.findByTeamId(teamId, userId))));
    }

    /**
     * 회의 상세 조회 API: 회의 정보와 참여자 목록을 반환한다.
     */
    @GetMapping("/meetings/{meetingId}")
    @Operation(summary = "회의 상세 조회", description = "MEET-04")
    public ResponseEntity<ApiResponseDto<MeetingDetailResponse>> getMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.findById(meetingId, userId)));
    }

    /**
     * 회의 입장 API: 사용자가 해당 회의에 속해있는지 확인한다.
     */
    @PostMapping("/meetings/{meetingId}/join")
    @Operation(summary = "회의 입장", description = "MEET-05")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        meetingService.join(meetingId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "회의에 입장했습니다")));
    }

    /**
     * 회의 시작 API: Owner 권한으로 회의를 시작 상태로 전환한다.
     */
    @PutMapping("/meetings/{meetingId}/start")
    @Operation(summary = "회의 시작", description = "MEET-06 (Owner 전용)")
    public ResponseEntity<Void> startMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        meetingService.start(meetingId, userId);
        return ResponseEntity.ok().build();
    }

    /**
     * 회의 종료 API: Owner 권한으로 회의를 종료 상태로 전환한다.
     */
    @PutMapping("/meetings/{meetingId}/end")
    @Operation(summary = "회의 종료", description = "MEET-07 (Owner 전용)")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> endMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.end(meetingId, userId)));
    }

    /**
     * 진행 중 현황 API: 회의 내 이슈 현황을 요약한다.
     */
    @GetMapping("/meetings/{meetingId}/status")
    @Operation(summary = "진행 중 현황", description = "MEET-08")
    public ResponseEntity<ApiResponseDto<MeetingStatusResponse>> getMeetingStatus(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.getStatus(meetingId, userId)));
    }

    /**
     * 참여자 목록 API: 회의 참여자 정보를 반환한다.
     */
    @GetMapping("/meetings/{meetingId}/members")
    @Operation(summary = "참여자 목록")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingMemberResponse>>>> getMembers(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("members", meetingService.getMembers(meetingId, userId))));
    }
}
```

### IssueController.java (전체 교체)
```java
package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.IssueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1")
@Tag(name = "Issue", description = "안건 관리 API - 담당: 임찬혁")
public class IssueController {

    private final IssueService issueService;

    @Operation(summary = "결정문 조회 api", description = "issue id로 결정문을 조회합니다")
    @GetMapping("/issues/{issueId}/decision-record")
    public ResponseEntity<ApiResponseDto<?>> getDecisionRecord(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        DecisionRecordResponseDto data = issueService.getDecisionRecord(issueId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

    @Operation(summary = "안건 생성", description = "ISSUE-01")
    @PostMapping("/meetings/{meetingId}/issues")
    public ResponseEntity<ApiResponseDto<IssueResponse>> createIssue(
            @PathVariable Long meetingId,
            @RequestBody @Valid IssueCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(issueService.create(meetingId, userId, request)));
    }

    @Operation(summary = "안건 목록 조회", description = "ISSUE-04")
    @GetMapping("/meetings/{meetingId}/issues")
    public ResponseEntity<ApiResponseDto<Map<String, List<IssueListResponse>>>> getIssues(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("issues", issueService.findByMeetingId(meetingId, userId))));
    }

    @Operation(summary = "안건 상세 조회", description = "ISSUE-05")
    @GetMapping("/issues/{issueId}")
    public ResponseEntity<ApiResponseDto<IssueDetailResponse>> getIssue(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(issueService.findById(issueId, userId)));
    }

    @Operation(summary = "하위 안건 생성", description = "ISSUE-03")
    @PostMapping("/issues/{issueId}/sub-issues")
    public ResponseEntity<ApiResponseDto<SubIssueResponse>> createSubIssue(
            @PathVariable Long issueId,
            @RequestBody @Valid SubIssueCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(issueService.createSubIssue(issueId, userId, request)));
    }

    @Operation(summary = "안건 수정", description = "ISSUE-08 (Maintainer 전용)")
    @PutMapping("/issues/{issueId}")
    public ResponseEntity<ApiResponseDto<IssueDetailResponse>> updateIssue(
            @PathVariable Long issueId,
            @RequestBody @Valid IssueUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(issueService.update(issueId, userId, request)));
    }

    @Operation(summary = "안건 재오픈", description = "ISSUE-07 (Maintainer 전용)")
    @PutMapping("/issues/{issueId}/reopen")
    public ResponseEntity<Void> reopenIssue(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        issueService.reopen(issueId, userId);
        return ResponseEntity.ok().build();
    }
}
```

### BranchController.java (전체 교체)
```java
package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.BranchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Branch", description = "브랜치 관리 API - 담당: 임찬혁")
public class BranchController {

    private final BranchService branchService;

    /**
     * 브랜치 생성: 안건 기준으로 브랜치를 생성한다.
     */
    @PostMapping("/issues/{issueId}/branches")
    @Operation(summary = "브랜치 생성", description = "BRANCH-01")
    public ResponseEntity<ApiResponseDto<BranchResponse>> createBranch(
            @PathVariable Long issueId,
            @RequestBody @Valid BranchCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(branchService.create(issueId, userId, request)));
    }

    /**
     * 브랜치 목록 조회: 안건 내 브랜치 리스트를 반환한다.
     */
    @GetMapping("/issues/{issueId}/branches")
    @Operation(summary = "브랜치 목록 조회", description = "BRANCH-02")
    public ResponseEntity<ApiResponseDto<Map<String, List<BranchListResponse>>>> getBranches(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                ApiResponseDto.success(Map.of("branches", branchService.findByIssueId(issueId, userId))));
    }

    /**
     * 브랜치 상세 조회: 브랜치 정보와 커밋 수를 반환한다.
     */
    @GetMapping("/branches/{branchId}")
    @Operation(summary = "브랜치 상세 조회", description = "BRANCH-03")
    public ResponseEntity<ApiResponseDto<BranchDetailResponse>> getBranch(
            @PathVariable Long branchId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(branchService.findById(branchId, userId)));
    }

    /**
     * 브랜치 입장: 브랜치 접근 권한을 검증한다.
     */
    @PostMapping("/branches/{branchId}/join")
    @Operation(summary = "브랜치 입장", description = "BRANCH-05")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinBranch(
            @PathVariable Long branchId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        branchService.join(branchId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "브랜치에 입장했습니다")));
    }
}
```

### 수정 파일
- `backend/src/main/java/com/c208/loggy/controller/MeetingController.java`
- `backend/src/main/java/com/c208/loggy/controller/IssueController.java`
- `backend/src/main/java/com/c208/loggy/controller/BranchController.java`

---

## 3) 서비스 구현 변경

### MeetingServiceImpl.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.meeting.*;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;
    private final IssueRepository issueRepository;

    /**
     * 회의를 생성하고 생성자를 OWNER, 참여자를 MEMBER로 등록한다.
     */
    @Override
    @Transactional
    public MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request) {
        // 팀 존재 확인
        teamRepository.findById(teamId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_FOUND));

        // 요청자가 팀 멤버인지 검증
        validateTeamMember(teamId, userId);

        // 참여자 검증 (참여자가 팀 멤버인지)
        List<Long> participantIds = request.getParticipantIds();
        if (participantIds == null) {
            participantIds = List.of();
        }
        if (!participantIds.isEmpty()) {
            Set<Long> teamUserIds = teamMemberRepository.findByTeamId(teamId).stream()
                    .map(TeamMember::getUserId)
                    .collect(Collectors.toSet());
            if (!teamUserIds.containsAll(participantIds)) {
                throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
            }
        }

        Meeting meeting = Meeting.builder()
                .teamId(teamId)
                .owner(userId)
                .name(request.getName())
                .build();
        meetingRepository.save(meeting);

        // 생성자를 OWNER로 추가
        MeetingMember owner = MeetingMember.builder()
                .meetingId(meeting.getId())
                .userId(userId)
                .role(MeetingMemberRole.OWNER)
                .build();
        meetingMemberRepository.save(owner);

        // 참여자들을 MEMBER로 추가
        for (Long participantId : participantIds) {
            if (!participantId.equals(userId)) {
                MeetingMember member = MeetingMember.builder()
                        .meetingId(meeting.getId())
                        .userId(participantId)
                        .role(MeetingMemberRole.MEMBER)
                        .build();
                meetingMemberRepository.save(member);
            }
        }

        return MeetingResponse.from(meeting);
    }

    /**
     * 팀 기준 회의 목록을 최신순으로 조회한다.
     */
    @Override
    public List<MeetingListResponse> findByTeamId(Long teamId, Long userId) {
        validateTeamMember(teamId, userId);

        List<Meeting> meetings = meetingRepository.findByTeamIdOrderByCreatedAtDesc(teamId);
        if (meetings.isEmpty()) {
            return List.of();
        }

        List<Long> meetingIds = meetings.stream().map(Meeting::getId).toList();
        Map<Long, Long> counts = meetingMemberRepository.countByMeetingIdIn(meetingIds).stream()
                .collect(Collectors.toMap(
                        MeetingMemberRepository.MeetingMemberCountView::getMeetingId,
                        MeetingMemberRepository.MeetingMemberCountView::getMemberCount));

        return meetings.stream()
                .map(m -> MeetingListResponse.from(
                        m,
                        counts.getOrDefault(m.getId(), 0L).intValue()))
                .collect(Collectors.toList());
    }

    /**
     * 회의 상세 정보를 조회하고 참여자 응답을 구성한다.
     */
    @Override
    public MeetingDetailResponse findById(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        Meeting meeting = meetingRepository.findByIdWithMembers(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));

        List<Long> userIds = meeting.getMembers().stream().map(MeetingMember::getUserId).toList();
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<MeetingMemberResponse> memberResponses = meeting.getMembers().stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return MeetingMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .status(user != null ? user.getStatus().name() : "OFFLINE")
                            .role(m.getRole().name())
                            .build();
                })
                .toList();

        return MeetingDetailResponse.builder()
                .id(meeting.getId())
                .ownerId(meeting.getOwner())
                .name(meeting.getName())
                .status(meeting.getStatus().name())
                .createdAt(meeting.getCreatedAt())
                .startedAt(meeting.getStartedAt())
                .finishedAt(meeting.getFinishedAt())
                .members(memberResponses)
                .build();
    }

    /**
     * 사용자 회의 참여 여부를 검증한다.
     */
    @Override
    public void join(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);
    }

    /**
     * Owner 권한으로 회의를 시작 상태로 전환한다.
     */
    @Override
    @Transactional
    public void start(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() != MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_STARTED);
        }
        meeting.start();
    }

    /**
     * Owner 권한으로 회의를 종료하고 종료 응답을 반환한다.
     */
    @Override
    @Transactional
    public MeetingResponse end(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() == MeetingStatus.FINISHED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_FINISHED);
        }
        if (meeting.getStatus() == MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_NOT_STARTED);
        }
        meeting.end();
        return MeetingResponse.from(meeting);
    }

    /**
     * 회의 내 이슈 현황 요약을 반환한다.
     */
    @Override
    public MeetingStatusResponse getStatus(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        int open = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.OPEN);
        int inReview = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.IN_REVIEW);
        int closed = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.CLOSED);

        return MeetingStatusResponse.builder()
                .openIssues(open)
                .inReviewIssues(inReview)
                .closedIssues(closed)
                .build();
    }

    /**
     * 회의 참여자 목록을 조회한다.
     */
    @Override
    public List<MeetingMemberResponse> getMembers(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        List<MeetingMember> members = meetingMemberRepository.findByMeetingId(meetingId);
        List<Long> userIds = members.stream().map(MeetingMember::getUserId).toList();
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return members.stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return MeetingMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .status(user != null ? user.getStatus().name() : "OFFLINE")
                            .role(m.getRole().name())
                            .build();
                })
                .toList();
    }

    /**
     * 팀 멤버 여부를 검증한다.
     */
    private void validateTeamMember(Long teamId, Long userId) {
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
        }
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    /**
     * 회의와 사용자 권한을 조회하고 Owner 여부를 확인한다.
     */
    private Meeting getMeetingWithOwnerCheck(Long meetingId, Long userId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        if (meeting.getOwner() != null) {
            if (!meeting.getOwner().equals(userId)) {
                throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
            }
            return meeting;
        }

        MeetingMember member = meetingMemberRepository.findByMeetingIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_MEMBER));
        if (!member.isOwner()) {
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
        }
        return meeting;
    }
}
```

### IssueServiceImpl.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class IssueServiceImpl implements IssueService {

    private final DecisionRecordRepository decisionRecordRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final UserRepository userRepository;

    /**
     * DR-08: 결정문 조회 (타 담당자 구현 유지)
     */
    @Override
    public DecisionRecordResponseDto getDecisionRecord(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        DecisionRecord decisionRecord = decisionRecordRepository.findByIssueId(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));

        return DecisionRecordResponseDto.builder()
                .id(decisionRecord.getId())
                .issueName("금요일 배포 진행 여부")
                .routes(List.of("8팀", "백엔드"))
                .decider("함지수")
                .decisionOpinion(List.of("금요일18:00배포진행", "배포시 db포함"))
                .decisionReason("이유가 충분하고 합리적입니다.")
                .prReason(List.of("QA통과", "마이그레이션 분리로 리스크 감소"))
                .todos(List.of("월요일 아침에 서버 상태 확인", "부하테스트 한번 더 하기"))
                .aiCommitSummary(decisionRecord.getAiCommitSummary())
                .createdAt(decisionRecord.getCreatedAt())
                .build();
    }

    /**
     * 안건 생성 (결정권자 미지정 시 생성자 자동 설정)
     */
    @Override
    @Transactional
    public IssueResponse create(Long meetingId, Long userId, IssueCreateRequest request) {
        validateMeetingMember(meetingId, userId);

        Long maintainerId = request.getMaintainerId() != null ? request.getMaintainerId() : userId;

        Issue issue = Issue.builder()
                .meetingId(meetingId)
                .createdBy(userId)
                .maintainer(maintainerId)
                .issueName(request.getName())
                .issueDetail(request.getDetail())
                .build();

        issueRepository.save(issue);
        return IssueResponse.from(issue);
    }

    /**
     * 회의별 최상위 안건을 조회하고 하위 안건을 트리로 구성
     */
    @Override
    public List<IssueListResponse> findByMeetingId(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        List<Issue> allIssues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);
        if (allIssues.isEmpty()) {
            return List.of();
        }

        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(issue -> issue.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        return allIssues.stream()
                .filter(issue -> issue.getParentIssue() == null)
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(issue -> IssueListResponse.from(issue, 0, buildSubTree(childrenMap, issue.getId())))
                .collect(Collectors.toList());
    }

    /**
     * 하위 안건 트리 구성 (N+1 방지: 메모리에서 연결)
     */
    private List<IssueListResponse> buildSubTree(Map<Long, List<Issue>> childrenMap, Long parentIssueId) {
        List<Issue> children = childrenMap.getOrDefault(parentIssueId, List.of());
        return children.stream()
                .map(child -> IssueListResponse.from(child, 0, buildSubTree(childrenMap, child.getId())))
                .collect(Collectors.toList());
    }

    /**
     * 안건 상세 조회 (하위 안건 포함)
     */
    @Override
    public IssueDetailResponse findById(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        List<Issue> allIssues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(issue.getMeetingId());
        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(i -> i.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        List<IssueListResponse> subIssues = buildSubTree(childrenMap, issueId);

        // User 정보 조회
        List<Long> userIds = List.of(issue.getMaintainer(), issue.getCreatedBy());
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        User maintainer = userMap.get(issue.getMaintainer());
        User creator = userMap.get(issue.getCreatedBy());

        return IssueDetailResponse.builder()
                .id(issue.getId())
                .name(issue.getIssueName())
                .detail(issue.getIssueDetail())
                .status(issue.getStatus().name())
                .parentIssueId(issue.getParentIssue())
                .maintainer(MaintainerResponse.builder()
                        .id(issue.getMaintainer())
                        .displayName(maintainer != null ? maintainer.getDisplayName() : "Unknown")
                        .build())
                .createdBy(MaintainerResponse.builder()
                        .id(issue.getCreatedBy())
                        .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                        .build())
                .createdAt(issue.getCreatedAt())
                .updatedAt(issue.getUpdatedAt())
                .closedAt(issue.getClosedAt())
                .subIssues(subIssues)
                .build();
    }

    /**
     * 하위 안건 생성 (상위 안건 결정권자 상속)
     */
    @Override
    @Transactional
    public SubIssueResponse createSubIssue(Long issueId, Long userId, SubIssueCreateRequest request) {
        Issue parentIssue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_PARENT_NOT_FOUND));
        validateMeetingMember(parentIssue.getMeetingId(), userId);

        String detail = request.getDetail() != null ? request.getDetail() : "";

        Issue subIssue = Issue.builder()
                .meetingId(parentIssue.getMeetingId())
                .createdBy(userId)
                .maintainer(parentIssue.getMaintainer())
                .parentIssue(issueId)
                .issueName(request.getName())
                .issueDetail(detail)
                .build();

        issueRepository.save(subIssue);
        return SubIssueResponse.from(subIssue);
    }

    /**
     * 안건 수정 (maintainer 전용)
     */
    @Override
    @Transactional
    public IssueDetailResponse update(Long issueId, Long userId, IssueUpdateRequest request) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);
        validateMeetingMember(issue.getMeetingId(), userId);

        String name = request.getName() != null ? request.getName() : issue.getIssueName();
        String detail = request.getDetail() != null ? request.getDetail() : issue.getIssueDetail();

        issue.update(name, detail);
        return findById(issueId, userId);
    }

    /**
     * 안건 재오픈 (maintainer 전용, CLOSED 상태만 허용)
     */
    @Override
    @Transactional
    public void reopen(Long issueId, Long userId) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);
        validateMeetingMember(issue.getMeetingId(), userId);

        if (!issue.isClosed()) {
            throw new CustomException(ErrorCode.ISSUE_NOT_CLOSED);
        }

        issue.reopen();
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    /**
     * maintainer 권한 체크
     */
    private Issue getIssueWithMaintainerCheck(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!issue.getMaintainer().equals(userId)) {
            throw new CustomException(ErrorCode.ISSUE_NOT_MAINTAINER);
        }

        return issue;
    }
}
```

### BranchServiceImpl.java (전체 교체)
```java
package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.*;
import com.c208.loggy.repository.BranchChatStatsRepository.BranchCommitStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final BranchChatStatsRepository branchChatStatsRepository;
    private final UserRepository userRepository;

    /**
     * 브랜치 생성: 안건 존재/회의 참여자 여부/중복 이름을 검증한다.
     */
    @Override
    @Transactional
    public BranchResponse create(Long issueId, Long userId, BranchCreateRequest request) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        validateMeetingMember(issue.getMeetingId(), userId);

        if (branchRepository.existsByIssueIdAndName(issueId, request.getName())) {
            throw new CustomException(ErrorCode.BRANCH_NAME_DUPLICATE);
        }

        Branch branch = Branch.builder()
                .issueId(issueId)
                .createdBy(userId)
                .name(request.getName())
                .description(request.getDescription())
                .build();

        branchRepository.save(branch);
        return BranchResponse.from(branch);
    }

    /**
     * 브랜치 목록 조회: 브랜치 리스트와 commitCount를 반환한다.
     */
    @Override
    public List<BranchListResponse> findByIssueId(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        if (branches.isEmpty()) {
            return List.of();
        }

        List<Long> branchIds = branches.stream().map(Branch::getId).toList();
        Map<Long, BranchCommitStats> statsMap = branchChatStatsRepository.findCommitStatsByBranchIds(branchIds)
                .stream()
                .collect(Collectors.toMap(BranchCommitStats::branchId, s -> s));

        // User 정보 조회
        List<Long> creatorIds = branches.stream()
                .map(Branch::getCreatedBy)
                .distinct()
                .toList();
        Map<Long, User> userMap = userRepository.findByIdIn(creatorIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return branches.stream()
                .map(branch -> {
                    BranchCommitStats stats = statsMap.get(branch.getId());
                    long commitCount = stats != null ? stats.commitCount() : 0L;
                    User creator = userMap.get(branch.getCreatedBy());
                    return BranchListResponse.builder()
                            .id(branch.getId())
                            .name(branch.getName())
                            .status(branch.getStatus().name())
                            .createdBy(CreatorResponse.builder()
                                    .id(branch.getCreatedBy())
                                    .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                                    .build())
                            .commitCount((int) commitCount)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 브랜치 상세 조회: 브랜치 정보와 commitCount를 반환한다.
     */
    @Override
    public BranchDetailResponse findById(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        BranchCommitStats stats = branchChatStatsRepository.findCommitStatsByBranchIds(List.of(branchId))
                .stream()
                .findFirst()
                .orElse(null);
        long commitCount = stats != null ? stats.commitCount() : 0L;

        // User 정보 조회
        User creator = userRepository.findById(branch.getCreatedBy()).orElse(null);

        return BranchDetailResponse.builder()
                .id(branch.getId())
                .issueId(branch.getIssueId())
                .name(branch.getName())
                .description(branch.getDescription())
                .status(branch.getStatus().name())
                .createdBy(CreatorResponse.builder()
                        .id(branch.getCreatedBy())
                        .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                        .build())
                .createdAt(branch.getCreatedAt())
                .commitCount((int) commitCount)
                .build();
    }

    /**
     * 브랜치 입장: 브랜치 존재 및 회의 참여자 여부를 검증한다.
     */
    @Override
    public void join(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        validateMeetingMember(issue.getMeetingId(), userId);
    }

    /**
     * 브랜치 채택: 진행 중 브랜치를 ACCEPTED로 전환한다.
     */
    @Override
    @Transactional
    public void accept(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.accept();
    }

    /**
     * 브랜치 기각: 진행 중 브랜치를 REJECTED로 전환한다.
     */
    @Override
    @Transactional
    public void reject(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.reject();
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }
}
```

### 수정 파일
- `backend/src/main/java/com/c208/loggy/service/MeetingServiceImpl.java`
- `backend/src/main/java/com/c208/loggy/service/IssueServiceImpl.java`
- `backend/src/main/java/com/c208/loggy/service/BranchServiceImpl.java`

---

## 테스트 체크리스트
- [ ] JWT 토큰을 포함한 요청에서 userId가 정확히 반영됨
- [ ] 팀 멤버가 아닌 사용자는 Meeting 생성/목록 조회 시 403
- [ ] 회의 멤버가 아닌 사용자는 Issue/Branch 접근 시 403
- [ ] MeetingDetail/IssueDetail/BranchDetail에서 실제 displayName 반환
- [ ] 존재하지 않는 User ID 참조 시 "Unknown" 표시
- [ ] User status가 null인 경우 "OFFLINE" 폴백
- [ ] MeetingStatusResponse가 실제 Issue 개수로 반환됨

---

## 주의사항
- 타 담당자(Auth, Team, Chat, Proposal 등) 코드 변경 금지
- 공통 모듈 수정은 최소화
- API 스펙(`loggy_docs/03_API_SPEC.md`) 필드명과 응답 구조 유지

---

## 참고 문서
- `loggy_docs/03_API_SPEC.md`
- `loggy_docs/06_SECURITY.md`
- `loggy_docs/07_DB_SCHEMA.sql`
