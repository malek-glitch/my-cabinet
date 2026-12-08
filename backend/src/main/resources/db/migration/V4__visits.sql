-- Sessions ("séances", called visits in the code: the auth module already has sessions).
create table visits (
    id         text primary key,
    patient_id text    not null references patients (id) on delete cascade,
    visit_date text    not null check (visit_date glob '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
    notes      text    not null default '' check (length(notes) <= 2000),
    created_at integer not null,
    updated_at integer not null,
    version    integer not null default 0
) strict;

create index idx_visits_patient on visits (patient_id, visit_date desc);
create index idx_visits_date on visits (visit_date);

-- What was done: one line per act. teeth holds FDI numbers ('36,37'), validated in Kotlin.
create table visit_acts (
    id       text primary key,
    visit_id text    not null references visits (id) on delete cascade,
    position integer not null,
    teeth    text    not null default '' check (length(teeth) <= 60),
    act      text    not null check (length(act) between 1 and 300),
    version  integer not null default 0
) strict;

create index idx_visit_acts_visit on visit_acts (visit_id, position);

-- At most one prescription per visit.
create table prescriptions (
    id         text primary key,
    visit_id   text    not null unique references visits (id) on delete cascade,
    created_at integer not null,
    printed_at integer,
    version    integer not null default 0
) strict;

create table prescription_items (
    id              text primary key,
    prescription_id text    not null references prescriptions (id) on delete cascade,
    position        integer not null,
    medicine        text    not null check (length(medicine) between 1 and 200),
    dosage          text    not null default '' check (length(dosage) <= 200),
    duration        text    not null default '' check (length(duration) <= 100),
    version         integer not null default 0
) strict;

create index idx_prescription_items_prescription on prescription_items (prescription_id, position);

-- The agenda. starts_at is a wall-clock time in the cabinet ('YYYY-MM-DDTHH:MM').
create table appointments (
    id              text primary key,
    patient_id      text    not null references patients (id) on delete cascade,
    starts_at       text    not null check (starts_at glob '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]T[0-9][0-9]:[0-9][0-9]'),
    duration_min    integer not null default 30 check (duration_min between 5 and 480),
    reason          text    not null default '' check (length(reason) <= 200),
    status          text    not null default 'PLANNED' check (status in ('PLANNED', 'DONE', 'CANCELLED', 'MISSED')),
    -- the visit that scheduled it ("next session"), and the visit that took place
    source_visit_id text    references visits (id) on delete set null,
    visit_id        text    references visits (id) on delete set null,
    created_at      integer not null,
    updated_at      integer not null,
    version         integer not null default 0
) strict;

create index idx_appointments_starts on appointments (starts_at);
create index idx_appointments_patient on appointments (patient_id, starts_at);
create index idx_appointments_source_visit on appointments (source_visit_id);
