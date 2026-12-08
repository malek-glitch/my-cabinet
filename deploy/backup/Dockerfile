# Nightly encrypted backups of the SQLite database (see backup.sh).
FROM alpine:3.22
RUN apk add --no-cache sqlite age tzdata
COPY backup.sh restore-into-volume.sh /usr/local/bin/
RUN chmod 755 /usr/local/bin/backup.sh /usr/local/bin/restore-into-volume.sh
ENTRYPOINT ["/usr/local/bin/backup.sh"]
