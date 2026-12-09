# Configuration

Everything is configured with environment variables, read from `.env` at the repository root:

- **Docker Compose** reads `.env` and passes each container only the variables it needs.
- **`./gradlew bootRun`** imports `.env` too. Real environment variables win over it.

`.env` format: one `KEY=value` per line, no quotes, no comments after a value.

## Backend

| Variable | Default | Description |
|---|---|---|
| `APP_NAME` | `Cabinet Dr Larbi` | Shown in the app and in the authenticator app's account name. |
| `APP_TIME_ZONE` | `Africa/Tunis` | The cabinet's time zone: appointment times are wall-clock times there. Compose sets it from `TZ`. |
| `DATA_DIR` | `./data` | Folder holding `cabinet.db`. Docker uses `/data` (a volume). |
| `DATABASE_POOL_SIZE` | `4` | Connections to SQLite. One writer at a time anyway. |
| `JWT_SECRET` | none | 32+ characters, required. `openssl rand -base64 48`. Changing it signs nobody out (sessions live in the database); browsers just refresh. |
| `JWT_ISSUER` | `my-cabinet` | |
| `JWT_ACCESS_TTL` | `15m` | Lifetime of an access token. |
| `JWT_REFRESH_TTL` | `30d` | A session ends after this long without use. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | none | The dentist's account. Created at startup **only when the database has no account**; ignored afterwards. Password: 8 to 64 characters. |
| `ADMIN_FULL_NAME` | `Docteur` | The account's display name at creation. |
| `CORS_ALLOWED_ORIGINS` | empty | Only for a client on another origin. The normal setup is same-origin. |
| `RATE_LIMIT_ENABLED` | `true` | Sign-in throttling. Turn it off only for end-to-end tests. |
| `SPRING_PROFILES_ACTIVE` | | `prod` in Docker: JSON logs, no Swagger, refuses example secrets. |

## Docker Compose (production)

| Variable | Default | Description |
|---|---|---|
| `COMPOSE_FILE` | | `compose.prod.yaml` on the server. |
| `APP_DOMAIN` | none | The public domain, required. |
| `TZ` | `Africa/Tunis` | Container time zone. Also sets `APP_TIME_ZONE`. |
| `BACKUP_AGE_RECIPIENT` | none | age **public** key backups are encrypted to. Required: the backup service won't write unencrypted backups. |
| `BACKUP_RETENTION_DAYS` | `30` | Encrypted backups older than this are deleted. |
| `BACKUP_INTERVAL_SECONDS` | `86400` | Time between backups. |
| `BACKEND_IMAGE`, `FRONTEND_IMAGE`, `APP_VERSION` | local builds | Run images built by CI instead of building on the server. |
| `BACKEND_MEMORY`, `FRONTEND_MEMORY` | `768m`, `256m` | Container memory limits. |

## Frontend

| Variable | Where | Description |
|---|---|---|
| `ORIGIN` | runtime | The public URL (`https://<APP_DOMAIN>`). Set by compose. |
| `API_INTERNAL_URL` | runtime | Where server-side rendering reaches the API inside Docker. Set by compose. |
| `VITE_API_URL` | build | Empty: the API is on the same origin, which is the normal setup. |

## Runtime settings

These change without a redeploy, from the app's **Settings** pages: the idle lock under
**Security**, the print layout under **Printing**. They're declared in
`backend/.../settings/Settings.kt` and stored through `/api/v1/admin/settings` (the dentist's
account is the admin).

| Key | Default | |
|---|---|---|
| `security.idleLockMinutes` | `15` | Minutes without activity before the screen locks. `0` turns it off. |
| `print.paper` | `A5` | `A5`, or `A4_TOP` (template on the top half of A4 sheets). |
| `print.nameTop`, `print.nameLeft` | `42`, `18` | Patient name position, mm from the top-left corner. |
| `print.dateTop`, `print.dateLeft` | `42`, `100` | Date position, mm. |
| `print.bodyTop`, `print.bodyLeft`, `print.bodyWidth`, `print.bodyHeight` | `58`, `15`, `118`, `120` | The medicines block, mm. Text shrinks to fit it. |
| `print.fontSize` | `11` | Points. |
| `print.showAge` | `true` | Print the age next to the name. |
