#!/usr/bin/env bash
# First-time setup, on the server, after deploy/ship.sh has uploaded the images:
#   cd ~/my-cabinet && deploy/setup.sh
#
# Asks a few questions, writes .env (random JWT secret, a generated password for the dentist's
# account), sets up HTTPS routing in Traefik (starting a Traefik in ~/traefik if the server
# has none), then starts the app. Run it once; afterwards edit .env and `docker compose up -d`.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() { echo "✗ $*" >&2 && exit 1; }
ask() { # ask VAR "Question" [default]
	local answer
	read -rp "$2${3:+ [$3]}: " answer
	printf -v "$1" '%s' "${answer:-${3:-}}"
}

[ -f .env ] && fail ".env already exists. Edit it, or delete it to start over (the database is kept)."
command -v docker > /dev/null || fail "Docker isn't installed (docs/DEPLOYMENT.md, step 1)."
command -v openssl > /dev/null || fail "openssl is missing: sudo apt install openssl"
for image in my-cabinet-backend my-cabinet-frontend my-cabinet-backup; do
	docker image inspect "$image:latest" > /dev/null 2>&1 || fail "Image $image is missing: run deploy/ship.sh from your computer first."
done

echo "Cabinet Dr Larbi: first-time setup. Ctrl+C to stop at any point; nothing is written until the end."
echo
ask DOMAIN "Domain the app will answer on (its DNS must already point to this server)"
[[ "$DOMAIN" =~ ^[A-Za-z0-9.-]+\.[A-Za-z]{2,}$ ]] || fail "Not a domain name: $DOMAIN"
ask EMAIL "The dentist's sign-in email"
[[ "$EMAIL" == *@*.* ]] || fail "Not an email address: $EMAIL"
ask FULL_NAME "Name shown in the app" "Dr Yasser Larbi"
echo "Backups are encrypted to an age PUBLIC key (made on your computer: age-keygen -o key.txt)."
ask AGE_KEY "age public key (age1...)"
[[ "$AGE_KEY" =~ ^age1[0-9a-z]{50,}$ ]] || fail "Not an age public key: it starts with age1 and is about 62 characters."
ask TIME_ZONE "Cabinet time zone" "Africa/Tunis"

if docker ps --format '{{.Image}}' | grep -q '^traefik'; then
	HAS_TRAEFIK=y
	echo "A Traefik is already running here: the app will join it."
else
	ask HAS_TRAEFIK "Is there a Traefik on this server already (y/n)" "n"
fi
if [ "$HAS_TRAEFIK" != y ]; then
	ask ACME_EMAIL "Email for Let's Encrypt (certificate expiry notices)" "$EMAIL"
fi

PASSWORD=$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-16)
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')

echo
echo "→ Writing .env"
(
	umask 077
	cat > .env << EOF
# Written by deploy/setup.sh. Every variable: docs/CONFIGURATION.md.
COMPOSE_FILE=compose.prod.yaml
APP_NAME=Cabinet Dr Larbi
APP_DOMAIN=$DOMAIN
TZ=$TIME_ZONE
JWT_SECRET=$JWT_SECRET
# Used only to create the account on an empty database. Delete this line once signed in.
ADMIN_EMAIL=$EMAIL
ADMIN_PASSWORD=$PASSWORD
ADMIN_FULL_NAME=$FULL_NAME
BACKUP_AGE_RECIPIENT=$AGE_KEY
BACKUP_RETENTION_DAYS=30
BACKUP_INTERVAL_SECONDS=86400
EOF
)
mkdir -p backups

echo "→ HTTPS routing"
docker network inspect edge > /dev/null 2>&1 || docker network create edge > /dev/null
ROUTES=$(sed "s/app\.example\.com/$DOMAIN/g" deploy/traefik/my-cabinet.yml)
if [ "$HAS_TRAEFIK" = y ]; then
	echo "$ROUTES" > my-cabinet.traefik.yml
	echo "  Copy $(pwd)/my-cabinet.traefik.yml into your Traefik's dynamic directory."
	echo "  It needs the entry point 'websecure', the resolver 'letsencrypt' and the 'edge' network."
else
	TRAEFIK_DIR="$HOME/traefik"
	mkdir -p "$TRAEFIK_DIR/dynamic" "$TRAEFIK_DIR/letsencrypt"
	cp deploy/traefik/standalone/docker-compose.yml "$TRAEFIK_DIR/"
	sed "s/you@example\.com/$ACME_EMAIL/" deploy/traefik/standalone/traefik.yml > "$TRAEFIK_DIR/traefik.yml"
	echo "$ROUTES" > "$TRAEFIK_DIR/dynamic/my-cabinet.yml"
	(cd "$TRAEFIK_DIR" && docker compose up -d)
	echo "  Traefik runs from $TRAEFIK_DIR (ports 80 and 443)."
fi

echo "→ Starting the app"
docker compose up -d --no-build
echo "  Waiting for it to be healthy…"
for _ in $(seq 1 60); do
	[ "$(docker compose ps backend --format '{{.Health}}')" = healthy ] && break
	sleep 3
done
docker compose ps

cat << EOF

✓ Done. Open https://$DOMAIN (the certificate can take a minute the first time).

  Sign in:  $EMAIL
  Password: $PASSWORD      (shown once; it's also in .env until you delete that line)

Right after signing in:
  1. Paramètres → Sécurité: change the password, then turn on two-step verification.
  2. Paramètres → Impression: calibrate the prescription on the pre-printed paper.
  3. Remove ADMIN_PASSWORD from .env (it only matters on an empty database).
  4. Check that a backup was written: docker compose logs backup
EOF
