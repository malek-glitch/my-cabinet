# Cabinet Dr Larbi

A web app for a dentist's practice: patient files, sessions, prescriptions printed on the
cabinet's pre-printed A5 paper, and the agenda. Built for one dentist, fast at the keyboard,
and careful with medical data.

## What it does

- **Patients:**
  - each file holds name, date of birth, phone and observations (allergies and history, highlighted wherever the patient appears);
  - search as you type, ignoring accents and case, or by phone number;
  - patients are archived instead of deleted.
- **Sessions:** one screen records the whole session, saved in one go:
  - what was done, one act per line, with the most frequent acts one click away;
  - an optional prescription (medicine, dosage, duration);
  - an optional next appointment (+1 week, +2 weeks, +1 month…).
- **Autocomplete and shortcuts:**
  - type `det` then Tab for *Détartrage*, `amox` for *Amoxicilline 1 g* with its usual dosage, or `postext` to fill a whole post-extraction prescription;
  - the catalog starts with common French acts and medicines, learns from what you type, and is editable under Settings → Catalogue.
- **Printing:**
  - prints only the medical part (patient name, age, date, medicines), positioned in millimetres on the pre-printed template;
  - A5 sheets or the top half of A4;
  - long prescriptions shrink to fit;
  - calibrated once with a gridded test print.
- **Agenda:**
  - day and week views, booking with patient search;
  - "Start session" from an appointment marks it done;
  - missed and cancelled appointments.
- **Keyboard:**
  - anywhere: `/` searches patients, `n` creates one;
  - in a session: Enter walks through the fields, Ctrl/⌘+S saves, Ctrl/⌘+P saves and prints;
  - in the agenda: ← → change the day.
- **Confidentiality:**
  - one account, no sign-up;
  - two-step verification (authenticator app);
  - the screen locks after inactivity (Settings → Security);
  - an activity log of sign-ins, prints and changes (Settings → Activity log);
  - nightly backups, encrypted to a key that never touches the server;
  - HTTPS only, strict CSP, never indexed.

The interface is in French.

## Stack

| | |
|---|---|
| Backend | Spring Boot 4.1, Kotlin, JDK 25, SQLite (one file), Flyway |
| Frontend | SvelteKit 2, Svelte 5 runes, Tailwind CSS 4, shadcn-svelte, Lucide icons |
| Deployment | Docker Compose on a VPS, behind Traefik (HTTPS), with an encrypted backup container |

Started from the [Liftoff](https://github.com/malek-glitch/liftoff) template.

## Develop

Needs JDK 25 and Node 24. No database server: SQLite is a file in `backend/data/`.

```bash
cp .env.example .env        # then set JWT_SECRET and ADMIN_PASSWORD (8+ characters)
cd backend && ./gradlew bootRun          # API on :8080, creates the account from .env
cd frontend && npm install && npm run dev   # app on http://localhost:5173
```

Sign in with `ADMIN_EMAIL` / `ADMIN_PASSWORD` from `.env`.

Checks:

```bash
cd backend && ./gradlew build                                   # unit + integration tests
cd frontend && npm run lint && npm run check && npm run test:unit -- --run && npm run build
cd frontend && E2E_BASE_URL=http://localhost:5173 npm run test:e2e   # backend with RATE_LIMIT_ENABLED=false
```

### Demo data

To present the app, start from an empty database and fill it with 12 realistic patients, their
history and an agenda around today:

```bash
# backend stopped: move the database aside (or delete it), then start the backend again
mv backend/data/cabinet.db backend/data/cabinet.db.bak
node scripts/demo-seed.mjs                  # API on :8080, account from .env
```

The script refuses to run when the cabinet already has patients. The dates are relative to the
day it runs, so seed it on the morning of the demo.

After changing an endpoint, regenerate the API types with `cd frontend && npm run gen:api`
(backend running).

## Docs

- [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md): VPS setup, HTTPS, backups and restore, printer calibration, security checklist
- [docs/CONFIGURATION.md](docs/CONFIGURATION.md): every environment variable and runtime setting
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how it's built and why
- [CLAUDE.md](CLAUDE.md): conventions for working on the code
