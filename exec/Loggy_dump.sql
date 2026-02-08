-- =========================================================
  -- Loggy 시연 시나리오 Mock Data
  -- 핀테크 특화 프로젝트 기획 회의
  -- =========================================================

  BEGIN;

  -- ---------------------------------------------------------
  -- 1) USERS (4명의 팀원)
  -- ---------------------------------------------------------
  INSERT INTO users (id, email, password_hash, display_name, status, created_at, updated_at)
  VALUES
      (1, 'changhyuk@example.com', '$2a$10$dummyhash1', '임찬혁', 'ONLINE', NOW() - INTERVAL '30 days', NOW()),
      (2, 'jinseo@example.com', '$2a$10$dummyhash2', '최진서', 'ONLINE', NOW() - INTERVAL '28 days', NOW()),
      (3, 'yujin@example.com', '$2a$10$dummyhash3', '정유진', 'ONLINE', NOW() - INTERVAL '25 days', NOW()),
      (4, 'byungheon@example.com', '$2a$10$dummyhash4', '장병헌', 'ONLINE', NOW() - INTERVAL '20 days', NOW());

  SELECT setval('users_id_seq', 4);

  -- ---------------------------------------------------------
  -- 2) TEAM (핀테크 특화 프로젝트팀)
  -- ---------------------------------------------------------
  INSERT INTO teams (id, name, created_at, updated_at)
  VALUES
      (1, '핀테크 특화 프로젝트팀', NOW() - INTERVAL '7 days', NOW());

  SELECT setval('teams_id_seq', 1);

  -- ---------------------------------------------------------
  -- 3) TEAM MEMBERS
  -- ---------------------------------------------------------
  INSERT INTO team_members (team_id, user_id, role, joined_at)
  VALUES
      (1, 1, 'LEADER', NOW() - INTERVAL '7 days'),   -- 임찬혁 (Leader)
      (1, 2, 'MEMBER', NOW() - INTERVAL '7 days'),   -- 최진서
      (1, 3, 'MEMBER', NOW() - INTERVAL '7 days'),   -- 정유진
      (1, 4, 'MEMBER', NOW() - INTERVAL '7 days');   -- 장병헌

  -- ---------------------------------------------------------
  -- 4) MEETING (핀테크 특화 프로젝트 기획 회의)
  -- ---------------------------------------------------------
  INSERT INTO meetings (id, team_id, owner, name, status, created_at, updated_at, started_at, finished_at)
  VALUES
      (1, 1, 1, '핀테크 특화 프로젝트 기획 회의', 'FINISHED',
       '2026-02-04 13:50:00+09', '2026-02-04 15:30:00+09',
       '2026-02-04 14:00:00+09', '2026-02-04 15:30:00+09');

  SELECT setval('meetings_id_seq', 1);

  -- ---------------------------------------------------------
  -- 5) MEETING MEMBERS
  -- ---------------------------------------------------------
  INSERT INTO meeting_members (meeting_id, user_id, role)
  VALUES
      (1, 1, 'OWNER'),   -- 임찬혁 (Owner)
      (1, 2, 'MEMBER'),  -- 최진서
      (1, 3, 'MEMBER'),  -- 정유진
      (1, 4, 'MEMBER');  -- 장병헌

  -- ---------------------------------------------------------
  -- 6) ISSUES (안건 2개)
  -- ---------------------------------------------------------
  INSERT INTO issues (id, meeting_id, created_by, maintainer, issue_name, issue_detail, status, created_at, updated_at,
  closed_at)
  VALUES
      -- Issue #1: 핀테크 프로젝트 주제 선정 (정유진이 등록, 정유진이 담당)
      (1, 1, 3, 3, 'Issue #1: 핀테크 프로젝트 주제 선정',
       '이번 특화 프로젝트의 메인 주제를 정합니다.',
       'CLOSED', '2026-02-04 14:05:00+09', '2026-02-04 15:00:00+09', '2026-02-04 15:00:00+09'),

      -- Issue #2: 기술 스택 선정 (장병헌이 등록, 장병헌이 담당)
      (2, 1, 4, 4, 'Issue #2: 기술 스택 선정',
       '프로젝트에 사용할 기술 스택을 결정합니다.',
       'CLOSED', '2026-02-04 15:05:00+09', '2026-02-04 15:25:00+09', '2026-02-04 15:25:00+09');

  SELECT setval('issues_id_seq', 2);

  -- ---------------------------------------------------------
  -- 7) BRANCHES (의견 브랜치)
  -- ---------------------------------------------------------
  INSERT INTO branches (id, issue_id, created_by, name, description, status, created_at)
  VALUES
      -- Issue #1 브랜치들
      (1, 1, 2, 'spending_analysis',
       '카드 내역 연동해서 카테고리별 소비 분석하고, AI가 절약 팁 추천해주는 기능',
       'ACCEPTED', '2026-02-04 14:10:00+09'),

      (2, 1, 4, 'asset_dashboard',
       '예적금, 주식, 부동산 등 전체 자산을 한눈에 보여주는 대시보드',
       'REJECTED', '2026-02-04 14:12:00+09'),

      -- Issue #2 브랜치들
      (3, 2, 2, 'stack_react',
       'React + Spring Boot 조합. 팀원 전원 경험 있음, 안정적인 레퍼런스 다수',
       'ACCEPTED', '2026-02-04 15:08:00+09'),

      (4, 2, 3, 'stack_nextjs',
       'Next.js + FastAPI 조합. 최신 트렌드, SSR 지원',
       'REJECTED', '2026-02-04 15:10:00+09');

  SELECT setval('branches_id_seq', 4);

  -- ---------------------------------------------------------
  -- 8) CHATS (커밋 채팅 - Branch scope)
  -- ---------------------------------------------------------
  INSERT INTO chats (id, scope_type, scope_id, user_id, chat_type, content, seq, send_at)
  VALUES
      -- Branch 1: spending_analysis 채팅
      (1, 'BRANCH', 1, 2, 'INFO',
       '카드 내역 연동해서 카테고리별 소비 분석하고, AI가 절약 팁 추천해주는 기능이요.',
       1, '2026-02-04 14:15:00+09'),

      (2, 'BRANCH', 1, 3, 'INFO',
       '오픈뱅킹 API 쓰면 여러 은행 계좌 한 번에 조회 가능해요.',
       2, '2026-02-04 14:18:00+09'),

      (3, 'BRANCH', 1, 1, 'QUESTION',
       '수익 모델은 어떻게 생각해요? 광고? 프리미엄?',
       3, '2026-02-04 14:22:00+09'),

      (4, 'BRANCH', 1, 2, 'ANSWER',
       '기본 무료 + 상세 리포트는 프리미엄으로 가면 될 것 같아요.',
       4, '2026-02-04 14:25:00+09'),

      -- Branch 2: asset_dashboard 채팅
      (5, 'BRANCH', 2, 4, 'INFO',
       '예적금, 주식, 부동산 등 전체 자산을 한눈에 보여주는 대시보드요.',
       1, '2026-02-04 14:16:00+09'),

      (6, 'BRANCH', 2, 4, 'OPINION',
       '포트폴리오 리밸런싱 알림 기능도 넣으면 차별화될 것 같아요.',
       2, '2026-02-04 14:20:00+09'),

      (7, 'BRANCH', 2, 3, 'QUESTION',
       '주식 API 연동이 좀 까다롭지 않을까요? 증권사마다 다르잖아요.',
       3, '2026-02-04 14:24:00+09'),

      (8, 'BRANCH', 2, 4, 'ANSWER',
       '한국투자증권 오픈API가 문서화 잘 되어 있어서 그거 쓰면 될 것 같아요.',
       4, '2026-02-04 14:28:00+09'),

      -- Branch 3: stack_react 채팅
      (9, 'BRANCH', 3, 2, 'INFO',
       'React + Spring Boot는 팀원 전원이 경험이 있어서 러닝커브가 없어요.',
       1, '2026-02-04 15:12:00+09'),

      (10, 'BRANCH', 3, 1, 'OPINION',
       '안정적인 레퍼런스가 많아서 트러블슈팅도 수월할 것 같아요.',
       2, '2026-02-04 15:14:00+09'),

      -- Branch 4: stack_nextjs 채팅
      (11, 'BRANCH', 4, 3, 'INFO',
       'Next.js + FastAPI는 최신 트렌드고 SSR 지원으로 SEO에 유리해요.',
       1, '2026-02-04 15:13:00+09'),

      (12, 'BRANCH', 4, 4, 'QUESTION',
       'FastAPI 경험 있는 사람이 있나요?',
       2, '2026-02-04 15:15:00+09'),

      (13, 'BRANCH', 4, 3, 'ANSWER',
       '저 혼자 경험이 있긴 한데, 팀 전체로 보면 학습 시간이 필요할 것 같아요.',
       3, '2026-02-04 15:17:00+09'),

      -- Issue scope 채팅 (초기 토론)
      (14, 'ISSUE', 1, 3, 'INFO',
       '핀테크 도메인에서 할 수 있는 주제 후보가 몇 개 있어요. 가계부 앱, 소비 패턴 분석, 자산 관리 대시보드 정도요.',
       1, '2026-02-04 14:06:00+09'),

      (15, 'ISSUE', 1, 4, 'OPINION',
       '가계부는 너무 흔하지 않나요? 차별화가 어려울 것 같아요.',
       2, '2026-02-04 14:07:00+09'),

      (16, 'ISSUE', 1, 2, 'OPINION',
       '소비 패턴 분석이면 AI 연동해서 인사이트 제공하는 게 좋을 것 같은데요.',
       3, '2026-02-04 14:08:00+09'),

      (17, 'ISSUE', 1, 1, 'INFO',
       '자산 관리 대시보드도 괜찮아 보이는데, 좀 더 구체적으로 논의해볼까요?',
       4, '2026-02-04 14:09:00+09');

  SELECT setval('chats_id_seq', 17);

  -- ---------------------------------------------------------
  -- 9) CHAT SESSIONS
  -- ---------------------------------------------------------
  INSERT INTO chat_sessions (id, scope_type, scope_id, created_at, updated_at, is_archived)
  VALUES
      (1, 'MEETING', 1, '2026-02-04 14:00:00+09', '2026-02-04 15:30:00+09', true),
      (2, 'ISSUE', 1, '2026-02-04 14:05:00+09', '2026-02-04 15:00:00+09', true),
      (3, 'ISSUE', 2, '2026-02-04 15:05:00+09', '2026-02-04 15:25:00+09', true),
      (4, 'BRANCH', 1, '2026-02-04 14:10:00+09', '2026-02-04 14:50:00+09', true),
      (5, 'BRANCH', 2, '2026-02-04 14:12:00+09', '2026-02-04 14:50:00+09', true),
      (6, 'BRANCH', 3, '2026-02-04 15:08:00+09', '2026-02-04 15:20:00+09', true),
      (7, 'BRANCH', 4, '2026-02-04 15:10:00+09', '2026-02-04 15:20:00+09', true);

  SELECT setval('chat_sessions_id_seq', 7);

  -- ---------------------------------------------------------
  -- 10) PROPOSALS (PR)
  -- ---------------------------------------------------------
  INSERT INTO proposals (id, issue_id, creator_id, title, pr_content, pr_reason, todos, created_at)
  VALUES
      -- Issue #1 PR (최진서가 생성)
      (1, 1, 2, '소비 패턴 분석 앱으로 진행 제안',
       '소비 패턴 분석 앱을 프로젝트 주제로 제안합니다. 오픈뱅킹 API를 활용하여 카드/계좌 내역을 연동하고, AI 기반 소비
  절약 팁 추천 기능을 구현합니다.',
       ARRAY['오픈뱅킹 API로 빠른 개발 가능', 'AI 연동으로 기술적 차별화 가능', '프리미엄 모델로 수익 구조 명확'],
       ARRAY['오픈뱅킹 API 문서 조사 (담당: 최진서, DUE: 2/6)', '경쟁 서비스 분석 (담당: 정유진, DUE: 2/7)'],
       '2026-02-04 14:45:00+09'),

      -- Issue #2 PR (최진서가 생성)
      (2, 2, 2, 'React + Spring Boot 기술 스택 제안',
       'React + Spring Boot 조합을 기술 스택으로 제안합니다. 팀원 전원이 경험이 있어 빠른 개발이 가능합니다.',
       ARRAY['팀원 전원 경험 있음', '안정적인 레퍼런스 다수', '트러블슈팅 용이'],
       ARRAY['프로젝트 초기 세팅 (담당: 장병헌, DUE: 2/5)'],
       '2026-02-04 15:18:00+09');

  SELECT setval('proposals_id_seq', 2);

  -- ---------------------------------------------------------
  -- 11) ACCEPTED BRANCHES
  -- ---------------------------------------------------------
  INSERT INTO accepted_branches (pr_id, branch_id)
  VALUES
      (1, 1),  -- PR 1 -> spending_analysis 브랜치 채택
      (2, 3);  -- PR 2 -> stack_react 브랜치 채택

  -- ---------------------------------------------------------
  -- 12) REVIEWS (PR 리뷰)
  -- ---------------------------------------------------------
  INSERT INTO reviews (id, pr_id, reviewer_id, status, comment, created_at)
  VALUES
      -- Issue #1 PR 리뷰 (임찬혁이 승인)
      (1, 1, 1, 'ACCEPTED',
       '오픈뱅킹 API 활용도가 높고 개발 일정 내 완성 가능할 것으로 판단. AI 추천 기능이 포트폴리오에 어필 포인트가 될
  것.',
       '2026-02-04 14:55:00+09'),

      -- Issue #2 PR 리뷰 (임찬혁이 승인)
      (2, 2, 1, 'ACCEPTED',
       '팀원 전원의 숙련도를 고려했을 때 React + Spring Boot가 적합. 일정 내 완성 가능성 높음.',
       '2026-02-04 15:22:00+09');

  SELECT setval('reviews_id_seq', 2);

  -- ---------------------------------------------------------
  -- 13) DECISION RECORDS
  -- ---------------------------------------------------------
  INSERT INTO decision_records (id, issue_id, pr_id, issue_title, issue_route, issue_maintainer,
                                accepted_branches, review_comment, pr_reason, todos, ai_commit_summary, created_at)
  VALUES
      -- Issue #1 결정 기록
      (1, 1, 1,
       '핀테크 프로젝트 주제 선정',
       '핀테크 특화 프로젝트팀 > 기획 회의 > Issue #1',
       '정유진',
       ARRAY['spending_analysis'],
       '오픈뱅킹 API 활용도가 높고 개발 일정 내 완성 가능할 것으로 판단. AI 추천 기능이 포트폴리오에 어필 포인트가 될
  것.',
       ARRAY['오픈뱅킹 API로 빠른 개발 가능', 'AI 연동으로 기술적 차별화 가능', '프리미엄 모델로 수익 구조 명확'],
       ARRAY['오픈뱅킹 API 문서 조사 (담당: 최진서, DUE: 2/6)', '경쟁 서비스 분석 (담당: 정유진, DUE: 2/7)'],
       '오픈뱅킹 API를 활용한 카드/계좌 내역 연동 방식 논의. AI 기반 소비 절약 팁 추천 기능 제안. 기본 무료 + 프리미엄
  리포트 수익 모델 합의.',
       '2026-02-04 15:00:00+09'),

      -- Issue #2 결정 기록
      (2, 2, 2,
       '기술 스택 선정',
       '핀테크 특화 프로젝트팀 > 기획 회의 > Issue #2',
       '장병헌',
       ARRAY['stack_react'],
       '팀원 전원의 숙련도를 고려했을 때 React + Spring Boot가 적합. 일정 내 완성 가능성 높음.',
       ARRAY['팀원 전원 경험 있음', '안정적인 레퍼런스 다수', '트러블슈팅 용이'],
       ARRAY['프로젝트 초기 세팅 (담당: 장병헌, DUE: 2/5)'],
       'React + Spring Boot 기술 스택 채택. 팀원 전원 경험 보유로 러닝커브 최소화. 안정적 레퍼런스 활용 가능.',
       '2026-02-04 15:25:00+09');

  SELECT setval('decision_records_id_seq', 2);

  -- ---------------------------------------------------------
  -- 14) MEETING RECORDS (회의록)
  -- ---------------------------------------------------------
  INSERT INTO meeting_records (id, meeting_id, content, created_at)
  VALUES
      (1, 1,
  '# [회의록] 핀테크 특화 프로젝트 기획 회의

  **기간:** 2026-02-04 14:00 ~ 15:30
  **참여:** 임찬혁, 최진서, 정유진, 장병헌
  **결정권자:** 임찬혁

  ---

  ## 1. 최종 결정 요약

  | 안건 | 결정 사항 |
  |------|-----------|
  | 프로젝트 주제 | 소비 패턴 분석 앱 |
  | 기술 스택 | React + Spring Boot |

  ---

  ## 2. TODO List

  ### [안건] 핀테크 프로젝트 주제 선정
  - [ ] (최진서) 오픈뱅킹 API 문서 조사 (DUE: 2/6)
  - [ ] (정유진) 경쟁 서비스 분석 (DUE: 2/7)

  ### [안건] 기술 스택 선정
  - [ ] (장병헌) 프로젝트 초기 세팅 (DUE: 2/5)

  ---

  ## 3. 안건별 상세 내용

  ### Issue #1: 핀테크 프로젝트 주제 선정
  - **결정:** 소비 패턴 분석 앱 (spending_analysis)
  - **근거:** 오픈뱅킹 API 활용, AI 차별화, 프리미엄 수익 모델
  - **회의 요약:** 오픈뱅킹 API를 활용한 카드/계좌 내역 연동 방식 논의. AI 기반 소비 절약 팁 추천 기능 제안. 기본 무료 +
  프리미엄 리포트 수익 모델 합의.

  ### Issue #2: 기술 스택 선정
  - **결정:** React + Spring Boot (stack_react)
  - **근거:** 팀원 전원 경험, 안정적 레퍼런스, 트러블슈팅 용이
  - **회의 요약:** 팀원 숙련도와 일정을 고려하여 React + Spring Boot 채택.
  ',
       '2026-02-04 15:30:00+09');

  SELECT setval('meeting_records_id_seq', 1);

  -- ---------------------------------------------------------
  -- 15) NOTIFICATIONS (알림)
  -- ---------------------------------------------------------
  INSERT INTO notifications (id, user_id, type, title, body, ref_type, ref_id, ref_detail_id, is_read, created_at)
  VALUES
      -- 팀 초대 알림
      (1, 2, 'TEAM_INVITE', '[초대] 팀 초대', '''핀테크 특화 프로젝트팀''에 초대되었습니다.', 'TEAM', 1, NULL, true,
  '2026-02-04 13:00:00+09'),
      (2, 3, 'TEAM_INVITE', '[초대] 팀 초대', '''핀테크 특화 프로젝트팀''에 초대되었습니다.', 'TEAM', 1, NULL, true,
  '2026-02-04 13:00:00+09'),
      (3, 4, 'TEAM_INVITE', '[초대] 팀 초대', '''핀테크 특화 프로젝트팀''에 초대되었습니다.', 'TEAM', 1, NULL, true,
  '2026-02-04 13:00:00+09'),

      -- 회의 초대 알림
      (4, 2, 'MEETING_INVITE', '[초대] 회의 초대', '''핀테크 특화 프로젝트 기획 회의''에 초대되었습니다.', 'REPO', 1,
  NULL, true, '2026-02-04 13:50:00+09'),
      (5, 3, 'MEETING_INVITE', '[초대] 회의 초대', '''핀테크 특화 프로젝트 기획 회의''에 초대되었습니다.', 'REPO', 1,
  NULL, true, '2026-02-04 13:50:00+09'),
      (6, 4, 'MEETING_INVITE', '[초대] 회의 초대', '''핀테크 특화 프로젝트 기획 회의''에 초대되었습니다.', 'REPO', 1,
  NULL, true, '2026-02-04 13:50:00+09'),

      -- 회의 시작 알림
      (7, 2, 'MEETING_START', '[알림] 회의 시작', '''핀테크 특화 프로젝트 기획 회의''가 시작되었습니다.', 'REPO', 1, NULL,
   true, '2026-02-04 14:00:00+09'),
      (8, 3, 'MEETING_START', '[알림] 회의 시작', '''핀테크 특화 프로젝트 기획 회의''가 시작되었습니다.', 'REPO', 1, NULL,
   true, '2026-02-04 14:00:00+09'),
      (9, 4, 'MEETING_START', '[알림] 회의 시작', '''핀테크 특화 프로젝트 기획 회의''가 시작되었습니다.', 'REPO', 1, NULL,
   true, '2026-02-04 14:00:00+09'),

      -- PR 알림 (Issue #1)
      (10, 1, 'PROPOSAL', '[PR] 새로운 제안', '최진서님이 ''소비 패턴 분석 앱으로 진행 제안''을 제안했습니다.', 'PR', 1,
  1, true, '2026-02-04 14:45:00+09'),

      -- PR 알림 (Issue #2)
      (11, 1, 'PROPOSAL', '[PR] 새로운 제안', '최진서님이 ''React + Spring Boot 기술 스택 제안''을 제안했습니다.', 'PR',
  2, 2, true, '2026-02-04 15:18:00+09');

  SELECT setval('notifications_id_seq', 11);

  -- ---------------------------------------------------------
  -- 16) AUDIT LOGS (감사 로그)
  -- ---------------------------------------------------------
  INSERT INTO audit_logs (id, actor_id, meeting_id, ref_type, ref_id, action, created_at)
  VALUES
      (1, 1, 1, 'MEETING', 1, 'MEETING_CREATED', '2026-02-04 13:50:00+09'),
      (2, 1, 1, 'MEETING', 1, 'MEETING_STARTED', '2026-02-04 14:00:00+09'),
      (3, 3, 1, 'ISSUE', 1, 'ISSUE_CREATED', '2026-02-04 14:05:00+09'),
      (4, 2, 1, 'BRANCH', 1, 'BRANCH_CREATED', '2026-02-04 14:10:00+09'),
      (5, 4, 1, 'BRANCH', 2, 'BRANCH_CREATED', '2026-02-04 14:12:00+09'),
      (6, 2, 1, 'PROPOSAL', 1, 'PR_CREATED', '2026-02-04 14:45:00+09'),
      (7, 1, 1, 'PROPOSAL', 1, 'PR_APPROVED', '2026-02-04 14:55:00+09'),
      (8, NULL, 1, 'ISSUE', 1, 'ISSUE_CLOSED', '2026-02-04 15:00:00+09'),
      (9, 4, 1, 'ISSUE', 2, 'ISSUE_CREATED', '2026-02-04 15:05:00+09'),
      (10, 2, 1, 'BRANCH', 3, 'BRANCH_CREATED', '2026-02-04 15:08:00+09'),
      (11, 3, 1, 'BRANCH', 4, 'BRANCH_CREATED', '2026-02-04 15:10:00+09'),
      (12, 2, 1, 'PROPOSAL', 2, 'PR_CREATED', '2026-02-04 15:18:00+09'),
      (13, 1, 1, 'PROPOSAL', 2, 'PR_APPROVED', '2026-02-04 15:22:00+09'),
      (14, NULL, 1, 'ISSUE', 2, 'ISSUE_CLOSED', '2026-02-04 15:25:00+09'),
      (15, 1, 1, 'MEETING', 1, 'MEETING_FINISHED', '2026-02-04 15:30:00+09');

  SELECT setval('audit_logs_id_seq', 15);

  COMMIT;