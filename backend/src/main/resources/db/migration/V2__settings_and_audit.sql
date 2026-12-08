-- Runtime settings: a row exists only when the default was changed (see Setting.kt).
create table app_settings (
    key        text primary key,
    value      text    not null,
    updated_at integer not null,
    updated_by text
) strict;

-- Append-only audit trail. No foreign keys: history must survive deletions.
create table audit_events (
    id           text primary key,
    occurred_at  integer not null,
    actor_id     text,
    actor_email  text,
    action       text    not null,
    target_type  text,
    target_id    text,
    target_label text,
    ip_address   text,
    details      text,
    version      integer not null default 0
) strict;

create index idx_audit_events_occurred on audit_events (occurred_at desc);
create index idx_audit_events_action on audit_events (action);
