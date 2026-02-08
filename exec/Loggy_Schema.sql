BEGIN;

-- ---------------------------------------------------------
-- 1) ENUM TYPES
-- ---------------------------------------------------------
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_status') THEN
    CREATE TYPE user_status AS ENUM ('ONLINE','OFFLINE','MEETING','EMPTY');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'oauth_provider') THEN
    CREATE TYPE oauth_provider AS ENUM ('GOOGLE','NAVER');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'team_member_role') THEN
    CREATE TYPE team_member_role AS ENUM ('LEADER','MEMBER');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'meeting_member_role') THEN
    CREATE TYPE meeting_member_role AS ENUM ('OWNER','MEMBER');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'meeting_status') THEN
    CREATE TYPE meeting_status AS ENUM ('CREATED','STARTED','FINISHED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'issue_status') THEN
    CREATE TYPE issue_status AS ENUM ('OPEN','IN_REVIEW','CLOSED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'branch_status') THEN
    CREATE TYPE branch_status AS ENUM ('ACCEPTED','REJECTED','INPROGRESS');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'review_status') THEN
    CREATE TYPE review_status AS ENUM ('REJECTED','ACCEPTED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'invite_status') THEN
    CREATE TYPE invite_status AS ENUM ('PENDING','ACCEPTED','REJECTED','CANCELED','EXPIRED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'friend_request_status') THEN
    -- Excel domain uses 'CANCELED' (single L)
    CREATE TYPE friend_request_status AS ENUM ('PENDING','ACCEPTED','REJECTED','CANCELED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'chat_scope_type') THEN
    -- chats scope: 'ISSUE','BRANCH'
    CREATE TYPE chat_scope_type AS ENUM ('ISSUE','BRANCH');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'chat_type') THEN
    -- No 'NONE'. NONE is ephemeral in Redis, not stored in DB.
    CREATE TYPE chat_type AS ENUM ('INFO','OPINION','QUESTION','ANSWER','TODO');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'chat_session_scope_type') THEN
    -- chat_sessions scope: 'MEETING','ISSUE','BRANCH'
    CREATE TYPE chat_session_scope_type AS ENUM ('MEETING','ISSUE','BRANCH');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'notification_ref_type') THEN
    CREATE TYPE notification_ref_type AS ENUM ('PR','REPO','TEAM');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'notification_type') THEN
    CREATE TYPE notification_type AS ENUM ('PROPOSAL','FRIEND_REQ','TEAM_INVITE','MEETING_INVITE','MEETING_START','MENTION','REOPEN');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'log_ref_type') THEN
    CREATE TYPE log_ref_type AS ENUM ('BRANCH','ISSUE','MEETING','PROPOSAL');
  END IF;
END $$;

-- ---------------------------------------------------------
-- 2) TABLES (order ensures FKs resolve on first run)
-- ---------------------------------------------------------

-- users
CREATE TABLE IF NOT EXISTS users (
  id            bigserial PRIMARY KEY,
  email         varchar(255) NOT NULL,
  password_hash text         NULL,
  display_name  varchar(80)  NOT NULL,
  status        user_status  NOT NULL DEFAULT 'OFFLINE',
  created_at    timestamptz  NOT NULL DEFAULT now(),
  updated_at    timestamptz  NOT NULL DEFAULT now(),
  deleted_at    timestamptz  NULL
);

-- teams
CREATE TABLE IF NOT EXISTS teams (
  id         bigserial PRIMARY KEY,
  name       varchar(80) NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NULL
);

-- auth_identities
CREATE TABLE IF NOT EXISTS auth_identities (
  id               bigserial PRIMARY KEY,
  user_id          bigint         NOT NULL,
  provider         oauth_provider NOT NULL,
  provider_user_id varchar(120)   NOT NULL
);

ALTER TABLE auth_identities
  ADD CONSTRAINT fk_auth_identities_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- user_sessions
CREATE TABLE IF NOT EXISTS user_sessions (
  id                 bigserial PRIMARY KEY,
  user_id            bigint      NOT NULL,
  refresh_token_hash text        NOT NULL,
  expires_at         timestamptz NOT NULL,
  revoked_at         timestamptz NULL,
  created_at         timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE user_sessions
  ADD CONSTRAINT fk_user_sessions_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- pw_reset_tokens
CREATE TABLE IF NOT EXISTS pw_reset_tokens (
  id         bigserial PRIMARY KEY,
  user_id    bigint      NOT NULL,
  token_hash text        NOT NULL,
  expires_at timestamptz NOT NULL,
  used_at    timestamptz NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE pw_reset_tokens
  ADD CONSTRAINT fk_pw_reset_tokens_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- team_members (PK: team_id + user_id)
CREATE TABLE IF NOT EXISTS team_members (
  team_id   bigint            NOT NULL,
  user_id   bigint            NOT NULL,
  role      team_member_role  NOT NULL DEFAULT 'MEMBER',
  joined_at timestamptz       NOT NULL,
  PRIMARY KEY (team_id, user_id)
);

ALTER TABLE team_members
  ADD CONSTRAINT fk_team_members_team
  FOREIGN KEY (team_id) REFERENCES teams(id) ON DELETE CASCADE;

ALTER TABLE team_members
  ADD CONSTRAINT fk_team_members_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- team_invites
CREATE TABLE IF NOT EXISTS team_invites (
  id              bigserial PRIMARY KEY,
  inviter_user_id bigint        NOT NULL,
  team_id         bigint        NOT NULL,
  target_user_id  bigint        NOT NULL,
  status          invite_status NOT NULL DEFAULT 'PENDING',
  created_at      timestamptz   NOT NULL,
  responded_at    timestamptz   NULL,
  expires_at      timestamptz   NULL
);

ALTER TABLE team_invites
  ADD CONSTRAINT fk_team_invites_inviter
  FOREIGN KEY (inviter_user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE team_invites
  ADD CONSTRAINT fk_team_invites_target
  FOREIGN KEY (target_user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE team_invites
  ADD CONSTRAINT fk_team_invites_team
  FOREIGN KEY (team_id) REFERENCES teams(id) ON DELETE CASCADE;

-- meetings
CREATE TABLE IF NOT EXISTS meetings (
  id          bigserial PRIMARY KEY,
  team_id     bigint         NOT NULL,
  owner       bigint         NULL,
  name        varchar(120)   NOT NULL,
  created_at  timestamptz    NOT NULL DEFAULT now(),
  updated_at  timestamptz    NOT NULL DEFAULT now(),
  status      meeting_status NOT NULL DEFAULT 'CREATED',
  started_at  timestamptz    NULL,
  finished_at timestamptz    NULL
);

ALTER TABLE meetings
  ADD CONSTRAINT fk_meetings_team
  FOREIGN KEY (team_id) REFERENCES teams(id) ON DELETE CASCADE,
  ADD CONSTRAINT fk_meetings_owner
  FOREIGN KEY (owner) REFERENCES users(id) ON DELETE SET NULL;

-- meeting_members (PK: meeting_id + user_id)
CREATE TABLE IF NOT EXISTS meeting_members (
  meeting_id bigint               NOT NULL,
  user_id    bigint               NOT NULL,
  role       meeting_member_role  NOT NULL DEFAULT 'MEMBER',
  PRIMARY KEY (meeting_id, user_id)
);

ALTER TABLE meeting_members
  ADD CONSTRAINT fk_meeting_members_meeting
  FOREIGN KEY (meeting_id) REFERENCES meetings(id) ON DELETE CASCADE;

ALTER TABLE meeting_members
  ADD CONSTRAINT fk_meeting_members_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- issues
CREATE TABLE IF NOT EXISTS issues (
  id           bigserial PRIMARY KEY,
  meeting_id   bigint       NOT NULL,
  created_by   bigint       NOT NULL,
  maintainer   bigint       NOT NULL,
  parent_issue bigint       NULL,
  issue_name   varchar(200) NOT NULL,
  issue_detail varchar(200) NOT NULL,
  status       issue_status NOT NULL DEFAULT 'OPEN',
  created_at   timestamptz  NOT NULL DEFAULT now(),
  updated_at   timestamptz  NOT NULL DEFAULT now(),
  closed_at    timestamptz  NULL
);

ALTER TABLE issues
  ADD CONSTRAINT fk_issues_meeting
  FOREIGN KEY (meeting_id) REFERENCES meetings(id) ON DELETE CASCADE;

ALTER TABLE issues
  ADD CONSTRAINT fk_issues_created_by
  FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE RESTRICT;

ALTER TABLE issues
  ADD CONSTRAINT fk_issues_maintainer
  FOREIGN KEY (maintainer) REFERENCES users(id) ON DELETE RESTRICT;

ALTER TABLE issues
  ADD CONSTRAINT fk_issues_parent_issue
  FOREIGN KEY (parent_issue) REFERENCES issues(id) ON DELETE SET NULL;

-- branches
CREATE TABLE IF NOT EXISTS branches (
  id             bigserial PRIMARY KEY,
  issue_id       bigint        NOT NULL,
  created_by     bigint        NOT NULL,
  name           varchar(80)   NOT NULL,
  description    text          NULL,
  created_at     timestamptz   NOT NULL,
  status         branch_status NOT NULL DEFAULT 'INPROGRESS'
);

ALTER TABLE branches
  ADD CONSTRAINT fk_branches_issue
  FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE;

ALTER TABLE branches
  ADD CONSTRAINT fk_branches_created_by
  FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE RESTRICT;

-- proposals (PR)
CREATE TABLE IF NOT EXISTS proposals (
  id         bigserial PRIMARY KEY,
  issue_id   bigint       NOT NULL,
  creator_id bigint       NOT NULL,
  title      varchar(200) NOT NULL,
  created_at timestamptz  NOT NULL,
  pr_content text         NULL,
  pr_reason  text[]       NULL,
  todos      text[]       NULL
);

ALTER TABLE proposals
  ADD CONSTRAINT fk_proposals_issue
  FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE;

ALTER TABLE proposals
  ADD CONSTRAINT fk_proposals_creator
  FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE RESTRICT;

-- reviews
CREATE TABLE IF NOT EXISTS reviews (
  id          bigserial PRIMARY KEY,
  pr_id       bigint        NOT NULL,
  reviewer_id bigint        NOT NULL,
  status      review_status NOT NULL,
  comment     text          NULL,
  created_at  timestamptz   NOT NULL
);

ALTER TABLE reviews
  ADD CONSTRAINT fk_reviews_pr
  FOREIGN KEY (pr_id) REFERENCES proposals(id) ON DELETE CASCADE;

ALTER TABLE reviews
  ADD CONSTRAINT fk_reviews_reviewer
  FOREIGN KEY (reviewer_id) REFERENCES users(id) ON DELETE RESTRICT;

-- decision_records
CREATE TABLE IF NOT EXISTS decision_records (
  id                bigserial PRIMARY KEY,
  issue_id          bigint       NOT NULL,
  pr_id             bigint       NOT NULL,
  issue_title       varchar(100) NULL,
  issue_route       varchar(200) NULL,
  issue_maintainer  varchar(200) NULL,
  accepted_branches text[]       NULL,
  review_comment    varchar(100) NULL,
  pr_reason         text[]       NULL,
  todos             text[]       NULL,
  ai_commit_summary text         NULL,
  created_at        timestamptz  NOT NULL
);

ALTER TABLE decision_records
  ADD CONSTRAINT fk_decision_records_issue
  FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE;

ALTER TABLE decision_records
  ADD CONSTRAINT fk_decision_records_pr
  FOREIGN KEY (pr_id) REFERENCES proposals(id) ON DELETE CASCADE;

-- accepted_branches
CREATE TABLE IF NOT EXISTS accepted_branches (
  pr_id     bigint NOT NULL,
  branch_id bigint NOT NULL,
  PRIMARY KEY (pr_id, branch_id)
);

ALTER TABLE accepted_branches
  ADD CONSTRAINT fk_accepted_branches_pr
  FOREIGN KEY (pr_id) REFERENCES proposals(id) ON DELETE CASCADE;

ALTER TABLE accepted_branches
  ADD CONSTRAINT fk_accepted_branches_branch
  FOREIGN KEY (branch_id) REFERENCES branches(id) ON DELETE CASCADE;

-- chats (커밋채팅: issue/branch scope)
CREATE TABLE IF NOT EXISTS chats (
  id          bigserial PRIMARY KEY,
  scope_type  chat_scope_type NOT NULL,
  scope_id    bigint          NOT NULL,
  user_id     bigint          NOT NULL,
  chat_type   chat_type       NULL,
  content     text            NOT NULL,
  seq         bigint          NOT NULL,
  send_at     timestamptz     NOT NULL,
  ref_chat_id bigint          NULL
);

ALTER TABLE chats
  ADD CONSTRAINT fk_chats_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE chats
  ADD CONSTRAINT fk_chats_ref_chat
  FOREIGN KEY (ref_chat_id) REFERENCES chats(id) ON DELETE SET NULL;

-- chat_sessions
CREATE TABLE IF NOT EXISTS chat_sessions (
  id          bigserial PRIMARY KEY,
  scope_type  chat_session_scope_type NOT NULL,
  scope_id    bigint                  NOT NULL,
  created_at  timestamptz             NOT NULL,
  updated_at  timestamptz             NULL,
  is_archived boolean                 NOT NULL
);

-- mentions
CREATE TABLE IF NOT EXISTS mentions (
  mention_id         bigserial PRIMARY KEY,
  chat_id            bigint      NOT NULL,
  mentioned_user_id  bigint      NOT NULL,
  created_at         timestamptz NOT NULL
);

ALTER TABLE mentions
  ADD CONSTRAINT fk_mentions_chat
  FOREIGN KEY (chat_id) REFERENCES chats(id) ON DELETE CASCADE;

ALTER TABLE mentions
  ADD CONSTRAINT fk_mentions_mentioned_user
  FOREIGN KEY (mentioned_user_id) REFERENCES users(id) ON DELETE CASCADE;

-- notifications
CREATE TABLE IF NOT EXISTS notifications (
  id            bigserial PRIMARY KEY,
  user_id       bigint                NOT NULL,
  type          notification_type     NOT NULL,
  title         varchar(200)          NOT NULL,
  body          text                  NOT NULL,
  ref_type      notification_ref_type NULL,
  ref_id        bigint                NULL,
  ref_detail_id bigint                NULL,
  is_read       boolean               NOT NULL DEFAULT false,
  created_at    timestamptz           NOT NULL,
  read_at       timestamptz           NULL
);

ALTER TABLE notifications
  ADD CONSTRAINT fk_notifications_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- audit_logs
CREATE TABLE IF NOT EXISTS audit_logs (
  id         bigserial PRIMARY KEY,
  actor_id   bigint       NULL,
  meeting_id bigint       NOT NULL,
  ref_type   log_ref_type NULL,
  ref_id     bigint       NULL,
  action     varchar(200) NOT NULL,
  created_at timestamptz  NOT NULL
);

ALTER TABLE audit_logs
  ADD CONSTRAINT fk_audit_logs_actor
  FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE audit_logs
  ADD CONSTRAINT fk_audit_logs_meeting
  FOREIGN KEY (meeting_id) REFERENCES meetings(id) ON DELETE CASCADE;

-- dm_sessions
CREATE TABLE IF NOT EXISTS dm_sessions (
  id              bigserial PRIMARY KEY,
  user1_id        bigint      NOT NULL,
  user2_id        bigint      NOT NULL,
  created_at      timestamptz NOT NULL DEFAULT now(),
  last_message_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_dm_sessions_user_order CHECK (user1_id < user2_id)
);

ALTER TABLE dm_sessions
  ADD CONSTRAINT fk_dm_sessions_user1
  FOREIGN KEY (user1_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE dm_sessions
  ADD CONSTRAINT fk_dm_sessions_user2
  FOREIGN KEY (user2_id) REFERENCES users(id) ON DELETE CASCADE;

-- dm_session_members
CREATE TABLE IF NOT EXISTS dm_session_members (
  session_id      bigint NOT NULL,
  user_id         bigint NOT NULL,
  last_read_dm_id bigint NULL,
  PRIMARY KEY (session_id, user_id)
);

ALTER TABLE dm_session_members
  ADD CONSTRAINT fk_dm_session_members_session
  FOREIGN KEY (session_id) REFERENCES dm_sessions(id) ON DELETE CASCADE;

ALTER TABLE dm_session_members
  ADD CONSTRAINT fk_dm_session_members_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

-- direct_messages
CREATE TABLE IF NOT EXISTS direct_messages (
  id         bigserial PRIMARY KEY,
  session_id bigint      NOT NULL,
  sender_id  bigint      NOT NULL,
  content    text        NOT NULL,
  seq        int         NOT NULL,
  send_at    timestamptz NOT NULL
);

ALTER TABLE direct_messages
  ADD CONSTRAINT fk_direct_messages_session
  FOREIGN KEY (session_id) REFERENCES dm_sessions(id) ON DELETE CASCADE;

ALTER TABLE direct_messages
  ADD CONSTRAINT fk_direct_messages_sender
  FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE dm_session_members
  ADD CONSTRAINT fk_dm_session_members_last_read_dm
  FOREIGN KEY (last_read_dm_id) REFERENCES direct_messages(id) ON DELETE SET NULL;

-- friend_requests
CREATE TABLE IF NOT EXISTS friend_requests (
  id                  bigserial PRIMARY KEY,
  request_sender_id   bigint                NOT NULL,
  request_receiver_id bigint                NOT NULL,
  status              friend_request_status NOT NULL DEFAULT 'PENDING',
  created_at          timestamptz           NOT NULL DEFAULT now(),
  responded_at        timestamptz           NULL,
  expires_at          timestamptz           NULL
);

ALTER TABLE friend_requests
  ADD CONSTRAINT fk_friend_requests_sender
  FOREIGN KEY (request_sender_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE friend_requests
  ADD CONSTRAINT fk_friend_requests_receiver
  FOREIGN KEY (request_receiver_id) REFERENCES users(id) ON DELETE CASCADE;

-- friendships (undirected)
CREATE TABLE IF NOT EXISTS friendships (
  user_id    bigint      NOT NULL,
  friend_id  bigint      NOT NULL,
  created_at timestamptz NOT NULL,
  PRIMARY KEY (user_id, friend_id),
  CONSTRAINT ck_friendships_order CHECK (user_id < friend_id)
);

ALTER TABLE friendships
  ADD CONSTRAINT fk_friendships_user
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE friendships
  ADD CONSTRAINT fk_friendships_friend
  FOREIGN KEY (friend_id) REFERENCES users(id) ON DELETE CASCADE;

-- meeting_records
CREATE TABLE IF NOT EXISTS meeting_records (
  id         bigserial PRIMARY KEY,
  meeting_id bigint      NOT NULL UNIQUE,
  content    text        NULL,
  created_at timestamptz NOT NULL
);

ALTER TABLE meeting_records
  ADD CONSTRAINT fk_meeting_records_meeting
  FOREIGN KEY (meeting_id) REFERENCES meetings(id) ON DELETE CASCADE;

-- ---------------------------------------------------------
-- 3) INDEXES
-- ---------------------------------------------------------

-- users
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email ON users(email);

-- auth_identities
CREATE UNIQUE INDEX IF NOT EXISTS ux_auth_identities_provider_uid
  ON auth_identities(provider, provider_user_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_auth_identities_user_provider
  ON auth_identities(user_id, provider);

-- user_sessions
CREATE UNIQUE INDEX IF NOT EXISTS ux_user_sessions_refresh_token_hash
  ON user_sessions(refresh_token_hash);
CREATE INDEX IF NOT EXISTS ix_user_sessions_user_id ON user_sessions(user_id);

-- pw_reset_tokens
CREATE UNIQUE INDEX IF NOT EXISTS ux_pw_reset_tokens_token_hash
  ON pw_reset_tokens(token_hash);
CREATE INDEX IF NOT EXISTS ix_pw_reset_tokens_user_id ON pw_reset_tokens(user_id);

-- team_members
CREATE INDEX IF NOT EXISTS ix_team_members_user_id ON team_members(user_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_team_one_leader
  ON team_members(team_id)
  WHERE role = 'LEADER';

-- team_invites
CREATE UNIQUE INDEX IF NOT EXISTS ux_team_invites_pending_unique
  ON team_invites(team_id, target_user_id)
  WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS ix_team_invites_team_status
  ON team_invites(team_id, status);
CREATE INDEX IF NOT EXISTS ix_team_invites_target_status
  ON team_invites(target_user_id, status);
CREATE INDEX IF NOT EXISTS ix_team_invites_status_expires
  ON team_invites(status, expires_at);

-- meetings
CREATE INDEX IF NOT EXISTS ix_meetings_team_created_at_desc
  ON meetings(team_id, created_at DESC);

-- meeting_members
CREATE INDEX IF NOT EXISTS ix_meeting_members_user_id ON meeting_members(user_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_meeting_one_owner
  ON meeting_members(meeting_id)
  WHERE role = 'OWNER';

-- issues
CREATE INDEX IF NOT EXISTS ix_issues_meeting_created_at
  ON issues(meeting_id, created_at);
CREATE INDEX IF NOT EXISTS ix_issues_meeting_status
  ON issues(meeting_id, status);

-- branches
CREATE UNIQUE INDEX IF NOT EXISTS ux_branches_issue_name
  ON branches(issue_id, name);
CREATE INDEX IF NOT EXISTS ix_branches_issue_created_at
  ON branches(issue_id, created_at);

-- proposals
CREATE INDEX IF NOT EXISTS ix_proposals_issue_id ON proposals(issue_id);

-- reviews
CREATE INDEX IF NOT EXISTS ix_reviews_pr_id ON reviews(pr_id);

-- decision_records
CREATE UNIQUE INDEX IF NOT EXISTS ux_decision_records_issue_id ON decision_records(issue_id);

-- chats
CREATE UNIQUE INDEX IF NOT EXISTS ux_chats_scope_seq
  ON chats(scope_type, scope_id, seq);

-- chat_sessions
CREATE UNIQUE INDEX IF NOT EXISTS ux_chat_sessions_scope
  ON chat_sessions(scope_type, scope_id);

-- mentions
CREATE INDEX IF NOT EXISTS ix_mentions_mentioned_user ON mentions(mentioned_user_id);

-- notifications
CREATE INDEX IF NOT EXISTS ix_notifications_user_created
  ON notifications(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_notifications_user_unread
  ON notifications(user_id, created_at DESC)
  WHERE is_read = false;

-- audit_logs
CREATE INDEX IF NOT EXISTS ix_audit_logs_meeting_created
  ON audit_logs(meeting_id, created_at DESC);

-- dm_sessions
CREATE UNIQUE INDEX IF NOT EXISTS ux_dm_sessions_pair
  ON dm_sessions(user1_id, user2_id);
CREATE INDEX IF NOT EXISTS ix_dm_sessions_user1_last_message_at
  ON dm_sessions(user1_id, last_message_at DESC);
CREATE INDEX IF NOT EXISTS ix_dm_sessions_user2_last_message_at
  ON dm_sessions(user2_id, last_message_at DESC);

-- direct_messages
CREATE UNIQUE INDEX IF NOT EXISTS ux_direct_messages_session_seq
  ON direct_messages(session_id, seq);
CREATE INDEX IF NOT EXISTS ix_direct_messages_session_id_id
  ON direct_messages(session_id, id);

-- friend_requests
CREATE UNIQUE INDEX IF NOT EXISTS ux_friend_requests_pending_unique
  ON friend_requests(request_sender_id, request_receiver_id)
  WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS ix_friend_requests_receiver_status
  ON friend_requests(request_receiver_id, status);
CREATE INDEX IF NOT EXISTS ix_friend_requests_sender_status
  ON friend_requests(request_sender_id, status);

-- friendships
CREATE INDEX IF NOT EXISTS ix_friendships_friend_id
  ON friendships(friend_id);

COMMIT;
