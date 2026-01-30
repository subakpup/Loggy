# Meeting/Issue/Branch 연동 테스트 가이드

## 작성자: 임찬혁
## 작성일: 2026-01-30
## 대상: JWT + Team/User 연동 후 API 테스트

---

## 사전 준비

### 1. 필요한 테스트 데이터

테스트를 위해 다음 데이터가 DB에 존재해야 합니다:

```sql
-- 1. 테스트 사용자 2명 (users 테이블)
-- 회원가입 API로 생성하거나 직접 INSERT

-- 2. 테스트 팀 1개 (teams 테이블)
-- Team API로 생성하거나 직접 INSERT

-- 3. 팀 멤버 등록 (team_members 테이블)
-- 사용자 2명을 팀에 등록
```

### 2. 테스트 사용자 생성 (회원가입)

```bash
# 사용자 1 회원가입
curl -X POST http://localhost:8080/api/v1/auth/signup \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user1@test.com",
    "password": "Test1234!",
    "displayName": "테스트유저1"
  }'

# 사용자 2 회원가입
curl -X POST http://localhost:8080/api/v1/auth/signup \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user2@test.com",
    "password": "Test1234!",
    "displayName": "테스트유저2"
  }'
```

> **참고**: 이메일 인증이 필요한 경우, `/api/v1/auth/email/send-code` → `/api/v1/auth/email/verify-code` 순서로 먼저 진행

---

## 테스트 흐름

### Step 1: 로그인하여 JWT 토큰 획득

```bash
# 사용자 1 로그인
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user1@test.com",
    "password": "Test1234!"
  }'
```

**응답 예시:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "...",
    "user": {
      "id": 1,
      "email": "user1@test.com",
      "displayName": "테스트유저1"
    }
  }
}
```

> **이후 모든 API 호출에 `Authorization: Bearer {accessToken}` 헤더 필요**

---

### Step 2: 팀 생성 및 멤버 등록

```bash
# 팀 생성 (Team API - 타 담당자 영역이지만 테스트 데이터 준비용)
curl -X POST http://localhost:8080/api/v1/teams \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {accessToken}" \
  -d '{
    "name": "테스트팀",
    "description": "테스트용 팀"
  }'
```

> **참고**: Team API는 permitAll 상태이므로 토큰 없이도 동작할 수 있음

---

## Meeting API 테스트

### MEET-01: 회의 생성

```bash
curl -X POST http://localhost:8080/api/v1/teams/{teamId}/meetings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {accessToken}" \
  -d '{
    "name": "테스트 회의",
    "participantIds": [1, 2]
  }'
```

**성공 응답 (201):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "name": "테스트 회의",
    "status": "CREATED"
  }
}
```

**실패 케이스:**
| 상황 | 예상 응답 |
|------|---------|
| 토큰 없음 | 401 Unauthorized |
| 팀 멤버 아님 | 403 TEAM_NOT_MEMBER |
| 팀 없음 | 404 TEAM_NOT_FOUND |
| 참여자가 팀 멤버 아님 | 403 TEAM_NOT_MEMBER |

---

### MEET-03: 회의 목록 조회

```bash
curl -X GET http://localhost:8080/api/v1/teams/{teamId}/meetings \
  -H "Authorization: Bearer {accessToken}"
```

**성공 응답 (200):**
```json
{
  "success": true,
  "data": {
    "meetings": [
      {
        "id": 1,
        "ownerId": 1,
        "name": "테스트 회의",
        "status": "CREATED",
        "participantCount": 2
      }
    ]
  }
}
```

**실패 케이스:**
| 상황 | 예상 응답 |
|------|---------|
| 팀 멤버 아님 | 403 TEAM_NOT_MEMBER |

---

### MEET-04: 회의 상세 조회

```bash
curl -X GET http://localhost:8080/api/v1/meetings/{meetingId} \
  -H "Authorization: Bearer {accessToken}"
```

**성공 응답 (200):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "ownerId": 1,
    "name": "테스트 회의",
    "status": "CREATED",
    "createdAt": "2026-01-29T10:00:00",
    "startedAt": null,
    "finishedAt": null,
    "members": [
      {
        "userId": 1,
        "displayName": "테스트유저1",
        "role": "OWNER",
        "status": "ONLINE"
      },
      {
        "userId": 2,
        "displayName": "테스트유저2",
        "role": "MEMBER",
        "status": "OFFLINE"
      }
    ]
  }
}
```

**확인 포인트:**
- [x] `displayName`이 실제 사용자 이름으로 표시되는지 (User1 → 테스트유저1)
- [x] `status`가 실제 사용자 상태로 표시되는지

**실패 케이스:**
| 상황 | 예상 응답 |
|------|---------|
| 회의 멤버 아님 | 403 MEETING_NOT_MEMBER |
| 회의 없음 | 404 MEETING_NOT_FOUND |

---

### MEET-08: 회의 상태 요약 (Issue 집계)

```bash
curl -X GET http://localhost:8080/api/v1/meetings/{meetingId}/status \
  -H "Authorization: Bearer {accessToken}"
```

**성공 응답 (200):**
```json
{
  "success": true,
  "data": {
    "openIssues": 3,
    "inReviewIssues": 1,
    "closedIssues": 2
  }
}
```

**확인 포인트:**
- [x] 실제 Issue 개수가 상태별로 집계되는지 (이전: 0, 0, 0 고정)

---

## Issue API 테스트

### ISSUE-01: 안건 생성

```bash
curl -X POST http://localhost:8080/api/v1/meetings/{meetingId}/issues \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {accessToken}" \
  -d '{
    "name": "배포 일정 논의",
    "detail": "금요일 배포 가능 여부 검토",
    "maintainerId": 1
  }'
```

**실패 케이스:**
| 상황 | 예상 응답 |
|------|---------|
| 회의 멤버 아님 | 403 MEETING_NOT_MEMBER |

---

### ISSUE-05: 안건 상세 조회

```bash
curl -X GET http://localhost:8080/api/v1/issues/{issueId} \
  -H "Authorization: Bearer {accessToken}"
```

**성공 응답 (200):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "name": "배포 일정 논의",
    "detail": "금요일 배포 가능 여부 검토",
    "status": "OPEN",
    "parentIssueId": null,
    "maintainer": {
      "id": 1,
      "displayName": "테스트유저1"
    },
    "createdBy": {
      "id": 1,
      "displayName": "테스트유저1"
    },
    "createdAt": "2026-01-29T10:00:00",
    "updatedAt": null,
    "closedAt": null,
    "subIssues": []
  }
}
```

**확인 포인트:**
- [x] `maintainer.displayName`이 실제 사용자 이름인지 (User1 → 테스트유저1)
- [x] `createdBy.displayName`이 실제 사용자 이름인지

---

## Branch API 테스트

### BRANCH-02: 브랜치 목록 조회

```bash
curl -X GET http://localhost:8080/api/v1/issues/{issueId}/branches \
  -H "Authorization: Bearer {accessToken}"
```

**성공 응답 (200):**
```json
{
  "success": true,
  "data": {
    "branches": [
      {
        "id": 1,
        "name": "옵션A-즉시배포",
        "status": "INPROGRESS",
        "createdBy": {
          "id": 1,
          "displayName": "테스트유저1"
        },
        "commitCount": 5
      }
    ]
  }
}
```

**확인 포인트:**
- [x] `createdBy.displayName`이 실제 사용자 이름인지

---

### BRANCH-03: 브랜치 상세 조회

```bash
curl -X GET http://localhost:8080/api/v1/branches/{branchId} \
  -H "Authorization: Bearer {accessToken}"
```

**확인 포인트:**
- [x] `createdBy.displayName`이 실제 사용자 이름인지

---

## 권한 검증 테스트 시나리오

### 시나리오 1: 팀 멤버가 아닌 사용자의 접근

1. 사용자3 생성 (팀에 미등록)
2. 사용자3 토큰으로 회의 생성 시도

```bash
# 사용자3 토큰으로 회의 생성 시도
curl -X POST http://localhost:8080/api/v1/teams/{teamId}/meetings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {user3_accessToken}" \
  -d '{"name": "테스트", "participantIds": []}'
```

**예상 응답 (403):**
```json
{
  "success": false,
  "error": {
    "code": "TEAM_NOT_MEMBER",
    "message": "팀 멤버가 아닙니다"
  }
}
```

---

### 시나리오 2: 회의 멤버가 아닌 사용자의 접근

1. 회의 생성 (참여자: user1만)
2. user2 토큰으로 안건 생성 시도

```bash
# user2 토큰으로 안건 생성 시도
curl -X POST http://localhost:8080/api/v1/meetings/{meetingId}/issues \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {user2_accessToken}" \
  -d '{"name": "테스트 안건"}'
```

**예상 응답 (403):**
```json
{
  "success": false,
  "error": {
    "code": "MEETING_NOT_MEMBER",
    "message": "회의 참여자가 아닙니다"
  }
}
```

---

### 시나리오 3: Maintainer가 아닌 사용자의 안건 수정

1. user1이 안건 생성 (maintainer: user1)
2. user2 토큰으로 안건 수정 시도

```bash
curl -X PUT http://localhost:8080/api/v1/issues/{issueId} \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {user2_accessToken}" \
  -d '{"name": "수정된 안건명"}'
```

**예상 응답 (403):**
```json
{
  "success": false,
  "error": {
    "code": "ISSUE_NOT_MAINTAINER",
    "message": "안건 결정권자가 아닙니다"
  }
}
```

---

## Postman/Swagger 테스트

### Swagger UI 사용

1. `http://localhost:8080/swagger-ui.html` 접속
2. **Authorize** 버튼 클릭
3. `Bearer {accessToken}` 입력
4. API 테스트 진행

### Postman Collection 구성

```
📁 Loggy Integration Test
├── 📁 Auth
│   ├── POST /auth/signup
│   └── POST /auth/login
├── 📁 Meeting
│   ├── POST /teams/{teamId}/meetings (회의 생성)
│   ├── GET /teams/{teamId}/meetings (회의 목록)
│   ├── GET /meetings/{meetingId} (회의 상세)
│   ├── POST /meetings/{meetingId}/join (회의 입장)
│   ├── PUT /meetings/{meetingId}/start (회의 시작)
│   ├── PUT /meetings/{meetingId}/end (회의 종료)
│   ├── GET /meetings/{meetingId}/status (상태 요약)
│   └── GET /meetings/{meetingId}/members (참여자 목록)
├── 📁 Issue
│   ├── POST /meetings/{meetingId}/issues (안건 생성)
│   ├── GET /meetings/{meetingId}/issues (안건 목록)
│   ├── GET /issues/{issueId} (안건 상세)
│   ├── POST /issues/{issueId}/sub-issues (하위 안건)
│   ├── PUT /issues/{issueId} (안건 수정)
│   └── PUT /issues/{issueId}/reopen (안건 재오픈)
└── 📁 Branch
    ├── POST /issues/{issueId}/branches (브랜치 생성)
    ├── GET /issues/{issueId}/branches (브랜치 목록)
    ├── GET /branches/{branchId} (브랜치 상세)
    └── POST /branches/{branchId}/join (브랜치 입장)
```

---

## 체크리스트

### 기능 검증
- [ ] JWT 토큰 포함 요청에서 userId 정확히 반영
- [ ] 토큰 없는 요청에서 401 응답
- [ ] 팀 멤버 아닌 사용자 → 403 TEAM_NOT_MEMBER
- [ ] 회의 멤버 아닌 사용자 → 403 MEETING_NOT_MEMBER
- [ ] Maintainer 아닌 사용자 → 403 ISSUE_NOT_MAINTAINER
- [ ] Owner 아닌 사용자 → 403 MEETING_NOT_OWNER

### displayName 검증
- [ ] MeetingDetailResponse.members[].displayName → 실제 이름
- [ ] MeetingMemberResponse.status → 실제 상태 (ONLINE/OFFLINE)
- [ ] IssueDetailResponse.maintainer.displayName → 실제 이름
- [ ] IssueDetailResponse.createdBy.displayName → 실제 이름
- [ ] BranchListResponse.createdBy.displayName → 실제 이름
- [ ] BranchDetailResponse.createdBy.displayName → 실제 이름

### 집계 검증
- [ ] MeetingStatusResponse → 실제 Issue 상태별 개수

### 엣지 케이스
- [ ] 존재하지 않는 User ID 참조 시 → "Unknown" 표시
- [ ] User status가 null인 경우 → "OFFLINE" 표시

---

## 빠른 테스트 스크립트

```bash
#!/bin/bash
# quick-test.sh

BASE_URL="http://localhost:8080/api/v1"

# 1. 로그인
echo "=== 로그인 ==="
TOKEN=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"user1@test.com","password":"Test1234!"}' \
  | jq -r '.data.accessToken')

echo "Token: ${TOKEN:0:50}..."

# 2. 회의 목록 조회
echo -e "\n=== 회의 목록 조회 ==="
curl -s -X GET "$BASE_URL/teams/1/meetings" \
  -H "Authorization: Bearer $TOKEN" | jq

# 3. 회의 상세 조회
echo -e "\n=== 회의 상세 조회 ==="
curl -s -X GET "$BASE_URL/meetings/1" \
  -H "Authorization: Bearer $TOKEN" | jq

# 4. 회의 상태 요약
echo -e "\n=== 회의 상태 요약 ==="
curl -s -X GET "$BASE_URL/meetings/1/status" \
  -H "Authorization: Bearer $TOKEN" | jq
```

---

## 참고

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- API Base URL: `/api/v1`
- 인증 방식: Bearer Token (Authorization 헤더)
