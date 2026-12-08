import { m } from '$lib/paraglide/messages';

/** French labels for the backend's audit action codes (AuditActions). Unknown codes show as-is. */
const LABELS: Record<string, () => string> = {
	'user.logged_in': m.activity_user_logged_in,
	'user.login_failed': m.activity_user_login_failed,
	'user.password_changed': m.activity_user_password_changed,
	'user.password_reset': m.activity_user_password_reset,
	'user.profile_updated': m.activity_user_profile_updated,
	'user.sessions_revoked': m.activity_user_sessions_revoked,
	'user.totp_enabled': m.activity_user_totp_enabled,
	'user.totp_disabled': m.activity_user_totp_disabled,
	'user.unlock_failed': m.activity_user_unlock_failed,
	'security.refresh_reuse_detected': m.activity_security_refresh_reuse,
	'patient.archived': m.activity_patient_archived,
	'patient.restored': m.activity_patient_restored,
	'visit.deleted': m.activity_visit_deleted,
	'prescription.printed': m.activity_prescription_printed,
	'admin.setting_changed': m.activity_setting_changed,
	'system.admin_bootstrapped': m.activity_account_created,
};

/** Failures and suspicious events, highlighted in the list. */
const WARNINGS = new Set(['user.login_failed', 'user.unlock_failed', 'security.refresh_reuse_detected']);

export function activityLabel(action: string): string {
	return LABELS[action]?.() ?? action;
}

export function isWarning(action: string): boolean {
	return WARNINGS.has(action);
}

/** A setting's name as the settings pages call it. */
function settingName(key: string): string {
	if (key === 'security.idleLockMinutes') return m.idle_lock_title();
	if (key.startsWith('print.')) return `${m.settings_print()} (${key.slice('print.'.length)})`;
	return key;
}

/** `{"key":"print.fontSize","from":"11","to":"12"}` → `Impression (fontSize) : 11 → 12`; other details as `key: value`. */
export function describeDetails(details: string | null | undefined): string {
	if (!details) return '';
	try {
		const parsed = JSON.parse(details) as Record<string, unknown>;
		if (typeof parsed.key === 'string' && 'to' in parsed) {
			return `${settingName(parsed.key)} : ${String(parsed.from ?? '')} → ${String(parsed.to ?? '')}`;
		}
		return Object.entries(parsed)
			.map(([key, value]) => `${key}: ${typeof value === 'string' ? value : JSON.stringify(value)}`)
			.join(' · ');
	} catch {
		return details;
	}
}

/** Where an event's subject can be opened, if it still exists. */
export function subjectHref(event: { action: string; targetType?: string | null; targetId?: string | null }) {
	if (!event.targetId) return null;
	if (event.targetType === 'patient') return `/patients/${event.targetId}`;
	if (event.targetType === 'visit' && event.action !== 'visit.deleted') return `/visits/${event.targetId}`;
	return null;
}
