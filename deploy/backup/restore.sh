#!/bin/sh
# Restores an encrypted backup made by the backup service, replacing the current database.
# Run from the repository root on the server:
#
#   deploy/backup/restore.sh backups/cabinet-20270101T030000Z.db.gz.age ~/cabinet-backup-key.txt
#
# The second argument is the age private key (age-keygen output). Bring it to the server only
# for the restore, then delete it again. A plain .db file (already decrypted elsewhere) works
# too, without a key. The app is stopped during the restore; the database it replaces is kept.
set -eu
umask 077

file=${1:?usage: deploy/backup/restore.sh <backup.db.gz.age | cabinet.db> [age-key.txt]}
key=${2:-}
[ -f "$file" ] || { echo "No such file: $file" >&2; exit 1; }
compose="docker compose -f compose.prod.yaml"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT INT TERM

case "$file" in
	*.age)
		[ -n "$key" ] && [ -f "$key" ] || { echo "An encrypted backup needs the age private key as 2nd argument." >&2; exit 1; }
		$compose run --rm --no-deps -T --entrypoint age -v "$(cd "$(dirname "$key")" && pwd)/$(basename "$key"):/key:ro" \
			backup -d -i /key < "$file" | gunzip > "$work/cabinet.db"
		;;
	*.db) cp "$file" "$work/cabinet.db" ;;
	*) echo "Expected a .db.gz.age backup or a .db file." >&2; exit 1 ;;
esac

# Check the backup before touching anything.
# </dev/null: docker must not swallow the confirmation typed (or piped) below.
swap() { $compose run --rm --no-deps -T --entrypoint restore-into-volume.sh -v "$work:/restore:ro" backup "$1" </dev/null; }
swap check

printf 'This replaces the live database with %s. Type "restore" to continue: ' "$file"
read -r answer
[ "$answer" = "restore" ] || { echo "Cancelled."; exit 1; }

$compose stop backend </dev/null
# Whatever happens from here, the backend comes back up.
trap 'rm -rf "$work"; $compose start backend' EXIT INT TERM
swap swap
echo "Restored $file."
