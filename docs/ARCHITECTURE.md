# Architecture

## Overview

```
Browser ── /api/* ──┐                        ┌────────── backend (Spring Boot, :8080) ───────────┐
        ── pages ───┤ Traefik (prod, :443)   │ Spring Security (JWT) → rate limit → controller   │
                    │ Vite proxy (dev, :5173)│ → service (@Transactional) → repository → SQLite  │
                    ▼                        └─────────────────────────────────┬─────────────────┘
           frontend (SvelteKit, :3000)                                         │
           login page server-rendered; the app runs in the browser      /data/cabinet.db (WAL)
                                                                               │
                                                     backup container ── .backup → gzip → age
```

- **One origin.** Pages and `/api` share the domain: Traefik (production) and Vite (development)
  route by path. No CORS to configure.
- **The API is the only source of truth.** The frontend has no database and no server
  endpoints besides `/healthz`.
- **One cabinet, one account.** There is no multi-tenancy: patients, sessions and the catalog
  belong to the cabinet. The account (role ADMIN) is created from `ADMIN_EMAIL`/`ADMIN_PASSWORD`
  on an empty database.

## Data

SQLite, one file, migrated by Flyway (`backend/src/main/resources/db/migration`).

```
patients ─┬─< visits ─┬─< visit_acts             (act; teeth 'FDI,FDI' only on older sessions)
          │           └─── prescriptions ─< prescription_items (medicine, dosage, duration)
          └─< appointments  (starts_at wall-clock; source_visit_id = booked from; visit_id = done in)

act_templates · medicine_templates · prescription_kits ─< prescription_kit_items   (autocomplete)
users · user_sessions ─< refresh_tokens · app_settings · audit_events
```

Conventions (top of `V1__identity.sql`):
- tables are `STRICT`;
- ids are UUIDv7 text;
- instants are epoch milliseconds;
- dates are `YYYY-MM-DD` text;
- appointment times are `YYYY-MM-DDTHH:MM` wall-clock text in the cabinet's zone
  (`APP_TIME_ZONE`), so the agenda never shifts with a server's time zone.

The converters live in `shared/persistence/SqliteConverters.kt`.

**Why SQLite:**
- one cabinet means one writer at a time, a few thousand patients, and a database that fits in memory;
- the whole database is one file: backing up is copying it consistently (`sqlite3 .backup`), and restoring is putting it back;
- nothing to tune, nothing listening on a port.

It runs in WAL mode (readers don't block the writer) with foreign keys on and a busy timeout.

**Searching names:** SQLite only folds ASCII case. Patients store a `search_key` (name without
accents, lower case) computed in Kotlin (`SearchText.fold`), and queries are folded the same
way. Every word of the query must match. A query of digits also matches the phone number.

## Backend modules

`tn.cabinet.app`, grouped by feature (`controller/ dto/ model/ repository/ service/`):

| Module | |
|---|---|
| `patient` | Files, search, archive. |
| `visit` | Sessions: acts (optional FDI teeth, validated by `Teeth`; the editor no longer asks for them), prescription, next appointment, all saved in one transaction. Print tracking. |
| `appointment` | Agenda: range queries, booking, reschedule, status. A session created from an appointment marks it done. |
| `catalog` | Acts, medicines, kits and their shortcuts. `CatalogLearner` (a `VisitSavedListener`) adds what's new and counts uses, in the session's transaction. Seeded by the Kotlin migration `db/migration/V6__Seed_catalog.kt`. |
| `auth`, `user` | Sign-in, rotating refresh tokens and sessions, TOTP (`Totp`, RFC 6238), password change, the `--reset-password` command. |
| `settings`, `audit`, `admin` | Runtime settings (print layout, idle lock), append-only audit log, their endpoints under `/api/v1/admin` (shown in the app's Settings pages). |
| `shared` | Configuration, security, RFC 9457 errors, paging, search folding, the cabinet clock. |

**Errors** are `application/problem+json` documents with a stable `code` (`patient.not_found`,
`conflict.stale`, …). Field errors come back as `fields`, keyed by path, e.g. `acts[1].teeth`.
The frontend translates codes, never `detail`.

**Optimistic locking:** patients, sessions and appointments carry a `version`. Saving a stale
copy answers 409 `conflict.stale` instead of overwriting another edit.

## Frontend

```
src/routes/
├── (auth)/login            server-rendered; second step for the TOTP code
├── (app)/                  browser-only, signed in, idle lock
│   ├── agenda              home: day/week
│   ├── patients            list + search, new, [id] file (timeline, upcoming)
│   ├── patients/[id]/visits/new, visits/[id]   the session editor
│   └── settings            profile, security (password, TOTP, idle lock, sessions), catalogue,
│                           printing, activity (the audit log)
└── (print)/print           the sheet only: prescription/[visitId], test (calibration grid)
```

- **Session editor** (`lib/components/visits/`): one form for acts, prescription and next
  appointment. On wide screens the acts are on the left, prescription and appointment on the right.
  - Acts are one field per line, with an empty line always at the end. Enter moves down,
    Backspace on an empty line moves up, and the six most used acts are chips.
  - The prescription and the next appointment open from "add" buttons. A prescription starts
    from kit chips or the medicine field.
  - Blank rows are dropped before validation. API field errors map back onto rows (`formPath`).
  - Teeth from older sessions are kept as they were and shown as a badge. The patient file's
    teeth chart only appears when there are some.
- **Autocomplete** (`lib/catalog/`, `AutocompleteInput.svelte`):
  - the catalog is loaded once and ranked in the browser on every keystroke (`rank()`), so there's no request per key;
  - Enter only takes a suggestion that clearly matches (its shortcut, or the start of its label), so free text is never replaced by surprise.
- **Printing** (`lib/components/print/`): the sheet is the page. A `@page` rule sets the paper
  size with no margins, and every zone is absolutely positioned in `mm` from the print settings.
  `PrescriptionSheet` shrinks the font until the medicines fit. The same component draws the
  preview on the calibration page.
- **Idle lock** (`lib/auth/idle-lock.svelte.ts`): an opaque screen after inactivity, remembered
  across reloads and tabs. The app underneath is `inert`. Unlocking checks the password with the
  API.

## Security model

- **Tokens:** a 15-minute access JWT plus a rotating, hashed refresh token per device. Reusing
  a spent refresh token revokes the session. A security version embedded in tokens makes a
  password change or reset take effect at once.
- **Second factor:** TOTP, with a replayed code refused (`totp_last_step`). The way back from a
  lost phone or password is server access: `--reset-password` turns TOTP off.
- **Rate limits:** sign-in, unlock, 2FA changes.
- **Audit:**
  - logged: sign-ins and failures, unlock failures, password and 2FA changes, settings changes, prints, archive/restore, deleted sessions;
  - each event is written in the same transaction as the change, or in its own for a failed attempt.
- **Browser:**
  - strict CSP (`script-src 'self'`);
  - no third-party requests, so the TOTP QR code is drawn locally;
  - `noindex` everywhere.
- **At rest:**
  - the database file is mode 600 on a volume owned by the container's non-root user;
  - backups are age-encrypted to a public key, and the private key stays off the server.

## Trade-offs

- **Tokens in localStorage** (from the template): one code path, no CSRF to handle. A script
  injected into the page could read them. The strict CSP is the defense, plus short access
  tokens and refresh-reuse detection.
- **No encryption of the live database file.** Someone with root on the VPS can read it. That
  same person could read the app's memory too. Hardening the server (SSH keys, updates,
  firewall) is what protects it. Backups, which travel, are encrypted.
- **Single instance.** Rate limits, caches and the SQLite writer live in one process, which is
  right for one cabinet.
