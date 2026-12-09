# Deployment

Cabinet Dr Larbi runs on one small VPS with Docker: a backend container (Spring Boot + the SQLite
file on a volume), a frontend container (SvelteKit), a backup container, and Traefik in front
for HTTPS. 1 vCPU and 1 GB of RAM are enough for one cabinet.

```
Internet ──443──▶ Traefik ──/api──▶ backend (:8080) ── /data/cabinet.db (volume)
                         └─────────▶ frontend (:3000)        ▲
                                                             └── backup ──▶ ./backups/*.db.gz.age
```

## 1. Server

A fresh Debian 13 or Ubuntu 24.04 server. As root:

```bash
adduser deploy && usermod -aG sudo deploy        # work as this user from now on
# Your SSH public key into /home/deploy/.ssh/authorized_keys, then lock SSH down:
sed -i 's/^#\?PasswordAuthentication.*/PasswordAuthentication no/; s/^#\?PermitRootLogin.*/PermitRootLogin no/' /etc/ssh/sshd_config
systemctl restart ssh

apt update && apt install -y ufw fail2ban unattended-upgrades
ufw default deny incoming && ufw allow OpenSSH && ufw allow 80,443/tcp && ufw enable
dpkg-reconfigure -plow unattended-upgrades      # automatic security updates

curl -fsSL https://get.docker.com | sh && usermod -aG docker deploy
```

Docker publishes container ports past ufw. That's harmless here, because only Traefik
publishes ports (80/443).

## 2. Domain

Point an `A` record (and `AAAA` for IPv6) for your domain, for example `cabinet.example.com`,
to the server. Let's Encrypt needs it to resolve before Traefik can get a certificate.

## 3. Backup key (on your own computer, not the server)

Backups are encrypted with [age](https://age-encryption.org). The server only gets the
**public** key, so it can write backups but never read them. Generate the pair on your computer:

```bash
age-keygen -o cabinet-backup-key.txt     # prints "Public key: age1..."
```

Keep `cabinet-backup-key.txt` somewhere safe, off the server: a password manager, plus a USB
key in a drawer. **Without it, the backups can't be restored.**

## 4. Ship the app (from your computer)

The images are built on your computer and uploaded: the server never compiles anything (a
1 GB VPS can't fit a Gradle build). You need Docker Desktop, `ssh` and `rsync`:

```bash
deploy/ship.sh deploy@cabinet.example.com
```

It detects the server's CPU (amd64 or ARM) and builds for it, which takes about 2 minutes. It
uploads about 220 MB of images the first time, then copies the deployment files to
`~/my-cabinet` on the server. No git checkout is needed there.

## 5. Set up (on the server, once)

```bash
ssh deploy@cabinet.example.com
cd my-cabinet && deploy/setup.sh
```

It asks for:

- the domain;
- the dentist's sign-in email;
- the backup public key from step 3;
- whether a Traefik already runs on the server.

Then it:

1. writes `.env` (mode 600) with a random `JWT_SECRET` and a generated password for the account;
2. sets up HTTPS. With no Traefik, it starts one from `~/traefik` that gets Let's Encrypt
   certificates. With a Traefik, it writes `my-cabinet.traefik.yml` for you to copy into its
   dynamic directory;
3. starts the app and prints the address, the email and the password.

To change something later, edit `.env` and run `docker compose up -d`. Every variable is
described in [CONFIGURATION.md](CONFIGURATION.md).

## 6. First sign-in

Open `https://<your domain>` and sign in with the email and password that `setup.sh` printed. Then, right away:

1. **Paramètres → Sécurité:** change the password, then turn on two-step verification
   (authenticator app on the phone). Medical files are reachable from the internet: a password
   alone is not enough.
2. **Paramètres → Impression**: calibrate the prescription (see below).
3. Delete the `ADMIN_PASSWORD` line from `.env`: it only matters on an empty database.
4. `docker compose logs backup` should show "backup: wrote /backups/cabinet-….db.gz.age".

**Demo data, for a presentation, before real patients:** from your computer, fill the empty
cabinet with 12 realistic patients and an agenda around today:

```bash
DEMO_EMAIL=<the account email> DEMO_PASSWORD=<its password> node scripts/demo-seed.mjs https://cabinet.example.com
```

It refuses to run once there are patients. To go from demo to real use, empty the database
(on the server: `docker compose down && docker volume rm my-cabinet_cabinet-data && docker compose up -d`).
The account is then created again from `ADMIN_EMAIL`/`ADMIN_PASSWORD`, so put them back in `.env` first.

### Calibrating the prescription

1. Settings → Printing: choose the paper (A5 sheets, or the top half of A4 sheets).
2. **Print a test** on plain paper. In the print dialog, once and for all: paper **A5** (or A4),
   margins **none**, scale **100 %**, headers and footers **off**. The browser remembers it.
3. Lay the test over a pre-printed sheet against a window and read where each zone should go
   on the millimetre grid. Enter the distances, save, print another test, and repeat until it
   lines up.

## 7. Backups

The `backup` service writes `./backups/cabinet-<date>.db.gz.age`:

- now, then every `BACKUP_INTERVAL_SECONDS` (default daily);
- kept for `BACKUP_RETENTION_DAYS` (default 30).

Each backup is a consistent copy, taken safely while the app runs. It passes an integrity
check, is gzipped, then encrypted to your public key.

**Copy them off the server.** A backup that lives only on the server that died doesn't help.
Pulling from your own computer is simplest, and the files are encrypted, so any storage will do:

```bash
# on your computer, e.g. daily from cron or a scheduled task
rsync -a deploy@cabinet.example.com:my-cabinet/backups/ ~/cabinet-backups/
```

### Restore

Test it once, before you need it:

```bash
# on the server, with the private key brought over just for this
scp cabinet-backup-key.txt deploy@cabinet.example.com:/tmp/
deploy/backup/restore.sh backups/cabinet-20270101T030000Z.db.gz.age /tmp/cabinet-backup-key.txt
shred -u /tmp/cabinet-backup-key.txt
```

The script:

1. decrypts the backup and checks its integrity;
2. asks for confirmation;
3. stops the backend, swaps the database and starts the backend again.

The replaced database is kept next to the new one in the volume (`cabinet.db.before-restore-*`).
To restore on another machine instead, decrypt there with
`age -d -i key.txt file.db.gz.age | gunzip > cabinet.db` and pass the `.db` file to `restore.sh`.

## 8. Lost password

There is no email, so there's no "forgot password" link. On the server:

```bash
docker compose run --rm backend --reset-password
```

It prints a new random password, turns two-step verification off (the phone may be lost too),
and signs out every device. Sign in, then change the password and enable two-step
verification again.

## 9. Updates

From your computer, after committing the changes:

```bash
deploy/ship.sh deploy@cabinet.example.com
```

It builds, uploads and restarts. Database migrations run by themselves when the backend starts.
For a big update, take a backup first: on the server, `docker compose restart backup` and wait
for "wrote" in `docker compose logs backup`.

Each image is also tagged with its commit, so you can roll back: on the server, set
`APP_VERSION=<commit>` in `.env`, then run `docker compose up -d --no-build`.

## 10. Security checklist

- [ ] SSH: keys only, no root login; ufw allows 22, 80 and 443 only; unattended-upgrades on.
- [ ] `.env` is `chmod 600` and holds a random `JWT_SECRET` (the app refuses example values).
- [ ] Two-step verification is enabled on the account.
- [ ] Idle lock: Settings → Security → Automatic lock (default 15 minutes) suits the cabinet.
      The screen locks after that long without activity.
- [ ] Backups are encrypted (`BACKUP_AGE_RECIPIENT` set), copied off the server, and a restore
      has been tested. The private key is not on the server.
- [ ] The activity log (Settings → Activity log) shows sign-ins, failed sign-ins, password and
      two-step changes, prescriptions printed and patients archived.

What protects the data:

- **In transit:** HTTPS only (HSTS).
- **At rest:** the database file is private to the backend container's user (mode 600, on a
  Docker volume), and backups are encrypted.
- **The app itself:**
  - one account, with no sign-up;
  - rate-limited sign-in and two-step verification;
  - short-lived tokens with revocable sessions;
  - a strict Content Security Policy;
  - pages are never indexed.

## Troubleshooting

| Symptom | Check |
|---|---|
| Certificate errors | The domain resolves to the server; ports 80/443 are open; `docker logs traefik`. |
| 502 / 404 from Traefik | The routing file has your domain; backend and frontend are on the `edge` network (`docker network inspect edge`). |
| Backend restarts | `docker compose logs backend`. "JWT_SECRET still holds an example value" means: generate one. |
| `backup` keeps failing | `BACKUP_AGE_RECIPIENT` must be an `age1...` public key; `docker compose logs backup`. |
| Prescription prints shifted or shrunk | Print dialog: margins none, scale 100 %, right paper size. Then recalibrate. |
