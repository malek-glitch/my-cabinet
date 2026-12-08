#!/bin/sh
# Called by restore.sh inside a one-off backup container:
#   check   verify /restore/cabinet.db (before anything is stopped)
#   swap    replace /data/cabinet.db with it, keeping the original owner (backend stopped)
set -eu
umask 077
mode=${1:?usage: restore-into-volume.sh check|swap}

# A copy of a WAL database opens only where SQLite may create its -shm file: work in /tmp.
cp /restore/cabinet.db /tmp/cabinet.db
check=$(sqlite3 /tmp/cabinet.db "pragma integrity_check;")
[ "$check" = "ok" ] || { echo "The backup failed its integrity check: $check" >&2; exit 1; }
patients=$(sqlite3 /tmp/cabinet.db "select count(*) from patients;")
if [ "$mode" = "check" ]; then
	echo "Backup OK: $patients patients."
	exit 0
fi

owner=$(stat -c %u:%g /data)
if [ -f /data/cabinet.db ]; then
	mv /data/cabinet.db "/data/cabinet.db.before-restore-$(date -u +%Y%m%dT%H%M%SZ)"
fi
rm -f /data/cabinet.db-wal /data/cabinet.db-shm
cp /tmp/cabinet.db /data/cabinet.db
chown "$owner" /data/cabinet.db
chmod 600 /data/cabinet.db
echo "Database replaced ($patients patients). The previous one is kept next to it as cabinet.db.before-restore-*."
