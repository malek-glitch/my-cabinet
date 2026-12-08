-- Patient files. search_key and phone_digits are derived in Kotlin (SearchText) for searching.
create table patients (
    id           text primary key,
    last_name    text    not null check (length(last_name) between 1 and 100),
    first_name   text    not null check (length(first_name) between 1 and 100),
    birth_date   text    check (birth_date is null or birth_date glob '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    phone        text    check (phone is null or length(phone) <= 30),
    phone_digits text    not null default '',
    observations text    not null default '' check (length(observations) <= 5000),
    search_key   text    not null,
    archived     integer not null default 0 check (archived in (0, 1)),
    created_at   integer not null,
    updated_at   integer not null,
    version      integer not null default 0
) strict;

create index idx_patients_name on patients (archived, last_name collate nocase, first_name collate nocase);
create index idx_patients_updated on patients (archived, updated_at desc);
