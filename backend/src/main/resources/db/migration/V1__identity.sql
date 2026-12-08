-- Accounts and sessions. SQLite conventions used by every migration:
--   ids are UUID text, instants are epoch milliseconds (integer), dates are 'YYYY-MM-DD' text,
--   booleans are 0/1, and tables are STRICT so a wrong type fails instead of being stored.
-- Migrations are immutable once applied: change the schema with a new V<n>__*.sql file.

create table users (
    id               text primary key,
    email            text    not null unique collate nocase,
    password_hash    text,
    full_name        text    not null check (length(full_name) <= 120),
    role             text    not null default 'ADMIN' check (role in ('USER', 'ADMIN')),
    enabled          integer not null default 1 check (enabled in (0, 1)),
    security_version integer not null default 0,
    last_login_at    integer,
    created_at       integer not null,
    updated_at       integer not null,
    version          integer not null default 0
) strict;

-- One row per signed-in device.
create table user_sessions (
    id             text primary key,
    user_id        text    not null references users (id) on delete cascade,
    created_at     integer not null,
    last_used_at   integer not null,
    expires_at     integer not null,
    user_agent     text,
    ip_address     text,
    revoked_at     integer,
    revoked_reason text,
    version        integer not null default 0
) strict;

create index idx_user_sessions_user on user_sessions (user_id);
create index idx_user_sessions_expires on user_sessions (expires_at);

-- Rotating refresh tokens (SHA-256 only). Rotated rows are kept for reuse detection.
create table refresh_tokens (
    id         text primary key,
    session_id text    not null references user_sessions (id) on delete cascade,
    token_hash text    not null unique,
    created_at integer not null,
    rotated_at integer,
    version    integer not null default 0
) strict;

create index idx_refresh_tokens_session on refresh_tokens (session_id);
