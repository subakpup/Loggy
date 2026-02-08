# Loggy

> 개발팀 등 **기술적 의사결정이 필요한 팀**을 위한 **Git Flow 방식의 실시간 채팅 협업툴**

---

## 1️⃣ 개요

### 1.1 프로젝트 명

* **Loggy (로기)**

### 1.2 기획 배경 및 목적

#### 기획 배경

기존의 메신저 기반 협업 도구(Slack, Discord 등)는 실시간 소통에는 강점이 있으나,
회의 중 오간 대화가 하나의 채널에 뒤섞이며 **중요한 의사결정의 근거와 맥락이 쉽게 휘발**되는 문제가 있습니다.

특히 기술적 의사결정 과정에서 다음과 같은 한계가 반복적으로 발생합니다.

* "왜 이런 결정을 했지?"에 대한 근거 추적의 어려움
* 의견 충돌 과정이 기록으로 남지 않음
* 회의 종료 후 회의록 작성 비용이 과도하게 발생

#### 기획 목적

Loggy는 이러한 문제를 해결하기 위해 다음을 목표로 합니다.

* 회의의 흐름을 **트리(Tree) 구조로 시각화**하여 논의 과정을 투명하게 관리
* **Git Flow (Branch–Commit–PR–Merge)** 개념을 회의에 도입하여 의견 대립과 합의 과정을 구조화
* AI를 활용해 **결정문(Decision Record)** 과 **회의록(Meeting Minutes)** 을 자동 생성하여 문서화 비용 최소화

### 1.3 핵심 가치

* **Structure**
  중구난방인 대화를 안건(Issue)과 의견(Branch) 단위로 구조화

* **Persistence**
  잡담은 휘발시키고, 근거가 되는 핵심 발언(Commit)과 결과(Decision Record)만 영구 보존

* **Visualization**
  복잡한 회의 흐름을 Git Graph 형태로 직관적으로 파악

---

## 2️⃣ 시스템 프로세스 및 핵심 개념

### 2.1 Git Metaphor Mapping

| Git 개념       | 회의 시스템 매핑 | 설명                         |
| ------------ | --------- | -------------------------- |
| Repository   | 회의        | 특정 주제에 대한 전체 회의 공간         |
| Issue        | 안건        | 해결해야 할 문제 단위               |
| Branch       | 의견        | 서로 다른 입장별 토론 공간            |
| Commit       | 핵심 발언     | 태깅된 중요한 메시지                |
| Pull Request | 결정 제안     | 특정 의견을 최종안으로 채택 요청         |
| Review       | 검토        | 결정권자의 분석 및 판단              |
| Merge        | 의사결정      | 안건 종결 및 Decision Record 생성 |

---

## 3️⃣ 주요 기능

### 3.1 대시보드 및 팀 관리

* 팀(Workspace) 기반 협업
* 팀원 상태 표시 (온라인 / 오프라인 / 회의중 / 자리비움)
* Repository → Issue → Branch 트리 네비게이션
* 회의 상태 요약

  * 🔥 논의 중
  * 👀 리뷰 중
  * ✅ 결정 완료

---

### 3.2 실시간 회의 및 채팅

#### 채팅 정책

* **휘발성 채팅**: 일반 메시지는 회의 종료 시 자동 삭제
* **영구 커밋**: 태그가 지정된 메시지는 Commit으로 저장

#### 커밋 타입

* `INFO` : 사실 및 정보
* `OPINION` : 입장
* `QUESTION` : 질문
* `ANSWER` : 답변
* `TODO` : 할일

#### 브랜치 토론

* 의견 충돌 시 Branch 생성
* 브랜치별 독립 채팅 및 커밋 관리

#### 화이트보드 협업

* WebRTC 기반 실시간 화이트보드
* 동시 드로잉 

---

### 3.3 의사결정 프로세스

1. 의견 논의 정리
2. 제안 생성 (제안 근거 포함)
3. 결정권자 검토
4. 채택 또는 기각

#### Decision Record (결정문) 자동 생성

채택 시 아래 항목을 포함한 결정문 자동 생성

* 안건명
* 결정자
* 결정 의견(채택된 Branch)
* 결정 이유 (결정권자 작성)
* 제안 근거 (PR 작성자 작성)
* AI 회의 요약 (커밋 기반 3줄 요약)

---

### 3.4 회의 종료 및 문서화

* 회의 종료 시 전체 안건의 Decision Record 취합
* 마크다운 형식 회의록(Meeting Minutes) 자동 생성 및 수정 기능
* TODO 리스트 자동 정리

---

### 3.5 히스토리 시각화

* Git Graph 기반 트리 UI
* 노드 토글 UI (기본 접힘 상태)

---

## 4️⃣ 기술 스택 및 시스템 아키텍처

### Frontend

* TypeScript

* React

* Tailwind CSS

* WebRTC

### Backend

* Java 17
* Spring Boot
* Spring Security + JWT
* Spring WebSocket (STOMP)
* JPA (Hibernate)
* FastAPI (AI 서버)
* PostgreSQL
* Redis

### Infra

* Docker / Docker Compose
* CI/CD: Jenkins
* Nginx

### 시스템 아키텍처
![Loggy_SystemArchitecture](/uploads/2eabcbb84f31d3fa2508cfb18e383c05/Loggy_SystemArchitecture.jpg){width=900 height=577}

---

## 5️⃣ 데이터 보존 전략

### 휘발성 데이터

* 일반 채팅 메시지
* 태깅되지 않은 브랜치 메시지

> 회의 종료 시 자동 삭제

### 영구 데이터

* 핵심 채팅
* 안건/제안/리뷰
* 결정문
* 회의록

---

## 6️⃣ 기대 효과

1. 의사결정 속도 향상
2. 결정 히스토리 자산화
3. 회의 집중도 강화
4. 회의록 및 결정문 자동화

---

##
