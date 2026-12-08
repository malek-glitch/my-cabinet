-- Two-factor sign-in (TOTP, RFC 6238). The secret is base32; totp_last_step blocks replaying a code.
alter table users add column totp_secret text;
alter table users add column totp_enabled_at integer;
alter table users add column totp_last_step integer;
