#!/bin/sh
# Called by restore.sh inside a one-off backup container, with the backend stopped:
# replaces /data/cabinet.db with /restore/cabinet.db, keeping the original owner.
set -eu
umask 077
new=/restore/cabinet.db
check=$(sqlite3 "$new" "pragma integrity_check;")
[ "$check" = "ok" ] || { echo "The backup failed its integrity check: $check" >&2; exit 1; }
owner=$(stat -c %u:%g /data 2>/dev/null || echo 0:0)
if [ -f /data/cabinet.db ]; then
	mv /data/cabinet.db "/data/cabinet.db.before-restore-$(date -u +%Y%m%dT%H%M%SZ)"
fi
rm -f /data/cabinet.db-wal /data/cabinet.db-shm
cp "$new" /data/cabinet.db
chown "$owner" /data/cabinet.db
chmod 600 /data/cabinet.db
echo "Database replaced. The previous one is kept next to it as cabinet.db.before-restore-*."
