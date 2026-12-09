# CLAUDE.md

Notes for AI-assisted work on this repository. Keep them true: when the code changes, update
this file in the same commit. The human-facing docs live in `README.md` and `docs/`.

## Layout

```
backend/    Spring Boot 4 + Kotlin, JDK 25, Gradle, SQLite (package tn.cabinet.app)
frontend/   SvelteKit 2 + Svelte 5 runes, Tailwind 4, shadcn-svelte, Paraglide (French only)
deploy/     Traefik config, backup/restore scripts      compose.yaml, compose.prod.yaml at the root
docs/       CONFIGURATION, DEPLOYMENT, ARCHITECTURE
```

## Commands

```bash
cd backend && ./gradlew bootRun                         # API :8080, reads ../.env, SQLite in backend/data/
cd backend && ./gradlew build                           # all tests (temporary SQLite file, no Docker)
cd frontend && npm run dev                              # :5173, proxies /api to :8080
cd frontend && npm run lint && npm run check && npm run test:unit -- --run && npm run build
cd frontend && npm run gen:api                          # after any API change, backend running
docker compose up -d --build                            # whole stack behind Traefik on :8000
deploy/ship.sh user@host                                # production: build images here (server's CPU), upload, restart
deploy/setup.sh                                         # on the server, once: writes .env, HTTPS, first start
cd frontend && E2E_BASE_URL=http://localhost:5173 npm run test:e2e   # or against :8000 (RATE_LIMIT_ENABLED=false)
java -jar backend/build/libs/app.jar --reset-password   # new random password for the account (no email)
node scripts/demo-seed.mjs                              # demo patients/agenda into an EMPTY database (see README)
```

Before saying a change is done, run the checks for the side you touched: `./gradlew build`, or
`npm run lint && npm run check && npm run test:unit -- --run`.

## Backend conventions

- **Feature modules:** `auth`, `user`, `admin` (settings + audit log), `audit`, `settings`, plus the cabinet features as they land (`patient`, `visit`, `catalog`, `appointment`), and `shared` for cross-cutting code. Inside a module: `controller/ dto/ model/ repository/ service/`.
- **One account:** the dentist, created at startup from `ADMIN_EMAIL`/`ADMIN_PASSWORD` (role ADMIN). No sign-up, no email, no Google. A lost password is reset with `--reset-password` (`auth/service/PasswordResetCommand.kt`).
- **Schema (SQLite):** Flyway migrations (`db/migration/V<n>__name.sql`). Never edit an applied migration. Tables are `strict`; ids are UUID `text`, instants `integer` epoch millis, dates `text` ISO, booleans `integer` 0/1 (conventions at the top of `V1__identity.sql`, converters in `shared/persistence/SqliteConverters.kt`). Hibernate doesn't validate the schema (`ddl-auto: none`), so every mapping must be exercised by an integration test. SQLite's `lower()`/`like` ignore accents only for ASCII: search on a normalized column computed in Kotlin.
- **Errors:** throw the `AppException` subclasses (`shared/error/AppException.kt`) with a stable `code` like `note.not_found`. Responses are RFC 9457 problem documents. A new user-facing code also needs a message in the frontend's `errorMessage()` (`src/lib/api/errors.ts`).
- **Security:**
  - `/api/v1/admin/**` requires ADMIN; the role hierarchy is ADMIN > USER.
  - Methods can use `@PreAuthorize`.
  - Inject `CurrentUser` into controllers; never trust user ids from request bodies.
- **Invalidating tokens:** call `user.bumpSecurityVersion()` and evict `UserSecurityStateCache`, as `PasswordResetCommand` does.
- **Audit:** record security and admin actions with `AuditService.record(...)` inside the same transaction; for an event about a request that then fails (a rejected login), use `recordIndependently(...)`.
- **Config:** typed in `AppProperties`; each value maps to an environment variable in `application.yml`. A new variable must also be documented in `docs/CONFIGURATION.md` and added to `.env.example`, `compose.yaml` and `compose.prod.yaml` as relevant.
- **Tests:**
  - integration tests extend `support/IntegrationTest` (MockMvc, a temporary SQLite file per test JVM); `signUp()` creates a throwaway account so tests never disturb the shared admin;
  - unit tests use MockK;
  - the test admin is `admin@my-cabinet.test` / `Admin-Password-1`.
- **Jackson 3** (`tools.jackson`) is the API's JSON library. The Jackson 2 Kotlin module is only there so springdoc marks non-null fields as required.

## Frontend conventions

- **Svelte 5 runes only:** `$state`, `$derived`, `$effect`, `$props`. Use `$app/state`, never `$app/stores` (ESLint enforces it).
- **Rendering:** `(auth)` pages (login) are server-rendered; `/` redirects into the app. `(app)` is browser-only (`ssr = false`), because tokens live in localStorage. No `+page.server.ts` and no form actions, so the static SPA build keeps working.
- **API calls:**
  - always through `api` from `$lib/api/client` (typed by `schema.d.ts`, generated: don't edit it);
  - `call()` in components;
  - `callForPage()` in `load` functions, so failures become SvelteKit error pages;
  - API data in `load`, with `depends('app:<key>')` plus `invalidate('app:<key>')` after mutations.
- **Session:** `$lib/auth/session.svelte` (`session.user`, `session.isAdmin`, `signIn`, `signOut`). Don't read tokens directly.
- **Forms:** `createForm` from `$lib/forms/form.svelte` with zod schemas built from `$lib/forms/schemas`, plus the shadcn `Field` components. For edit forms, `initial: () => ({...})` and render inside `{#key id}`.
- **Text:** French only. Every visible string is still a Paraglide message (`m.key()`) in `frontend/messages/fr.json`, so a language can be added later. Plurals use the `sessions_count` format.
- **Layout:** logical CSS only (`ms-/me-/ps-/pe-/start-/end-/text-start`). `npm run lint` fails on `left-*`, `ml-*`, `text-left`, … Flip arrow icons with `rtl:rotate-180`. Format dates and numbers with `$lib/i18n/format`.
- **UI:**
  - shadcn-svelte components in `$lib/components/ui` (add new ones with the CLI);
  - app components in `$lib/components/app`;
  - icons from `@lucide/svelte/icons/<name>`;
  - toasts with `svelte-sonner`.
- **Navigation:** the sidebar comes from `$lib/config/nav.ts`. There is no separate admin area: everything the dentist configures (idle lock, print layout, catalogue, activity log) is a tab of `routes/(app)/settings`, even when its API lives under `/api/v1/admin`. Activity labels for audit codes live in `$lib/activity.ts`: add one when the backend adds an `AuditActions` code.
- **Security:** keep the CSP in `svelte.config.js` strict. No inline scripts (the theme script is `static/theme-init.js`), no `{@html}` with user content.

## Cabinet features

See `docs/ARCHITECTURE.md` for the design. When touching them:

- **Dates:** visit dates and birth dates are calendar days (`'YYYY-MM-DD'`): parse them with `parseLocalDate`/`formatLocalDate` from `$lib/i18n/format`, never `new Date('YYYY-MM-DD')` (that's UTC midnight). Appointment times are wall-clock (`LocalDateTime`, no zone); compare them with `CabinetClock` on the backend, never `Clock` (UTC).
- **Sessions** save acts, prescription and next appointment in one request (`VisitService`); keep it one transaction. A `VisitSavedListener` (the catalog learner) runs inside it.
- **Autocomplete:** the catalog is loaded once into `$lib/catalog/catalog.svelte` and ranked locally (`rank()`); call `catalog.refreshSoon()` after anything that can change it.
- **Printing:** the print view is `routes/(print)`; positions are mm from `print.*` settings (`$lib/components/print/layout.ts`). A new print setting needs a `Setting` entry and a field in `layout.ts`.
- **E2E tests** share one account: anything they change on it (password, 2FA) must be restored in a `finally`.

## Gotchas

- SQLite runs in WAL mode: a live copy of the database is `cabinet.db` **plus** `cabinet.db-wal`. Back it up with `sqlite3 cabinet.db ".backup out.db"`, never by copying the file alone.
- Run the jar with JDK 25 (`/usr/libexec/java_home -v 25`); `--enable-native-access=ALL-UNNAMED` silences the SQLite driver's native-library warning.
- `.env` is imported by Spring as a `.properties` file: no quotes, no comments after values.
- SvelteKit's server-side `fetch` adds an `Origin` header, which the backend's CORS check rejects. `hooks.server.ts` calls the platform `fetch` for API requests on purpose.
- Group layouts without pages lose their parent's `data` type in generated `$types`: add a page before relying on it.
- To stop a background `bootRun`, use a bracket pattern such as `pkill -f "[A]pplicationKt"`: a plain pattern also matches your own shell.
