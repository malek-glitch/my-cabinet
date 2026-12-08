#!/bin/sh
# Runs inside the `backup` service (compose.prod.yaml). Now, then every BACKUP_INTERVAL_SECONDS:
#   1. a consistent copy of the live database (sqlite3 .backup: safe while the app writes),
#   2. an integrity check of that copy,
#   3. gzip, then age encryption to BACKUP_AGE_RECIPIENT (a public key: the server can write
#      backups but never read them; the private key stays offline with the dentist),
#   4. deletion of encrypted backups older than BACKUP_RETENTION_DAYS.
# No plaintext copy outlives a run. Restore with deploy/backup/restore.sh.
set -eu
umask 077

: "${BACKUP_AGE_RECIPIENT:?set BACKUP_AGE_RECIPIENT (an age public key, age1...) in .env}"
: "${BACKUP_RETENTION_DAYS:=30}"
: "${BACKUP_INTERVAL_SECONDS:=86400}"
DB=/data/cabinet.db
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT INT TERM

backup_once() {
	if [ ! -f "$DB" ]; then
		echo "backup: $DB does not exist yet (has the backend started once?)" >&2
		return 1
	fi
	stamp=$(date -u +%Y%m%dT%H%M%SZ)
	out="/backups/cabinet-${stamp}.db.gz.age"
	rm -f "$WORK"/*
	sqlite3 "$DB" ".backup '$WORK/cabinet.db'"
	check=$(sqlite3 "$WORK/cabinet.db" "pragma integrity_check;")
	if [ "$check" != "ok" ]; then
		echo "backup: integrity check failed: $check" >&2
		return 1
	fi
	gzip -9 "$WORK/cabinet.db"
	age -r "$BACKUP_AGE_RECIPIENT" -o "$out.partial" "$WORK/cabinet.db.gz"
	mv "$out.partial" "$out"
	rm -f "$WORK"/*
	echo "backup: wrote $out ($(du -h "$out" | cut -f1))"
}

while true; do
	backup_once || echo "backup: FAILED, will retry at the next interval" >&2
	find /backups -name 'cabinet-*.db.gz.age' -type f -mtime "+${BACKUP_RETENTION_DAYS}" -print -delete
	sleep "$BACKUP_INTERVAL_SECONDS"
done
