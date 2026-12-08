-- Autocomplete catalog: acts, medicines (with default dosage and duration) and prescription
-- kits (several medicines in one go). Shortcuts are typed in the field and expanded with Tab
-- or Enter. Saving a session adds unknown acts and medicines and counts uses (CatalogLearner).
create table act_templates (
    id           text primary key,
    label        text    not null unique collate nocase check (length(label) between 1 and 300),
    shortcut     text    unique collate nocase check (shortcut is null or length(shortcut) between 1 and 20),
    usage_count  integer not null default 0,
    last_used_at integer,
    created_at   integer not null,
    updated_at   integer not null,
    version      integer not null default 0
) strict;

create table medicine_templates (
    id               text primary key,
    name             text    not null unique collate nocase check (length(name) between 1 and 200),
    default_dosage   text    not null default '' check (length(default_dosage) <= 200),
    default_duration text    not null default '' check (length(default_duration) <= 100),
    shortcut         text    unique collate nocase check (shortcut is null or length(shortcut) between 1 and 20),
    usage_count      integer not null default 0,
    last_used_at     integer,
    created_at       integer not null,
    updated_at       integer not null,
    version          integer not null default 0
) strict;

create table prescription_kits (
    id         text primary key,
    name       text    not null unique collate nocase check (length(name) between 1 and 100),
    shortcut   text    unique collate nocase check (shortcut is null or length(shortcut) between 1 and 20),
    created_at integer not null,
    updated_at integer not null,
    version    integer not null default 0
) strict;

create table prescription_kit_items (
    id       text primary key,
    kit_id   text    not null references prescription_kits (id) on delete cascade,
    position integer not null,
    medicine text    not null check (length(medicine) between 1 and 200),
    dosage   text    not null default '' check (length(dosage) <= 200),
    duration text    not null default '' check (length(duration) <= 100),
    version  integer not null default 0
) strict;

create index idx_prescription_kit_items_kit on prescription_kit_items (kit_id, position);
