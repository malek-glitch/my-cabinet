import { getLocale } from '$lib/paraglide/runtime';

// Arabic with Latin digits, the common choice in the Maghreb; use 'ar' for Arabic-Indic digits.
const INTL_LOCALES: Record<string, string> = { fr: 'fr-FR' };

const intlLocale = () => INTL_LOCALES[getLocale()] ?? getLocale();

export function formatDate(value: string | Date, options: Intl.DateTimeFormatOptions = { dateStyle: 'medium' }) {
	return new Intl.DateTimeFormat(intlLocale(), options).format(new Date(value));
}

export function formatDateTime(value: string | Date) {
	return formatDate(value, { dateStyle: 'medium', timeStyle: 'short' });
}

export function formatNumber(value: number) {
	return new Intl.NumberFormat(intlLocale()).format(value);
}

const UNITS: [Intl.RelativeTimeFormatUnit, number][] = [
	['year', 31_536_000],
	['month', 2_592_000],
	['week', 604_800],
	['day', 86_400],
	['hour', 3_600],
	['minute', 60],
	['second', 1],
];

/** "3 hours ago", "il y a 3 heures", "قبل 3 ساعات". */
export function formatRelative(value: string | Date, now = Date.now()) {
	const seconds = (new Date(value).getTime() - now) / 1000;
	const formatter = new Intl.RelativeTimeFormat(intlLocale(), { numeric: 'auto' });
	for (const [unit, size] of UNITS) {
		if (Math.abs(seconds) >= size || unit === 'second') return formatter.format(Math.round(seconds / size), unit);
	}
	return formatter.format(0, 'second');
}

// --- Calendar dates ('YYYY-MM-DD' from the API: birth dates, visit dates). They are days, not
// instants: parsing them with `new Date('1990-04-12')` would read UTC midnight and show the
// previous day west of Greenwich, so they're built in local time instead.

/** '1990-04-12' -> a local Date at midnight. */
export function parseLocalDate(iso: string): Date {
	const [year, month, day] = iso.split('-').map(Number);
	return new Date(year, month - 1, day);
}

/** A local Date -> '1990-04-12'. */
export function toIsoDate(date: Date): string {
	const pad = (n: number) => String(n).padStart(2, '0');
	return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function formatLocalDate(iso: string, options: Intl.DateTimeFormatOptions = { dateStyle: 'medium' }) {
	return formatDate(parseLocalDate(iso), options);
}

/** Completed years between [birthDate] and [today]. */
export function ageInYears(birthDate: string, today = new Date()): number {
	const birth = parseLocalDate(birthDate);
	let age = today.getFullYear() - birth.getFullYear();
	const beforeBirthday =
		today.getMonth() < birth.getMonth() || (today.getMonth() === birth.getMonth() && today.getDate() < birth.getDate());
	if (beforeBirthday) age -= 1;
	return age;
}

/** Today plus [days] (or [months]), as 'YYYY-MM-DD'. */
export function isoDateFromToday(
	{ days = 0, months = 0 }: { days?: number; months?: number },
	today = new Date(),
): string {
	const date = new Date(today.getFullYear(), today.getMonth() + months, today.getDate() + days);
	return toIsoDate(date);
}

/** A local date ('YYYY-MM-DD') and time ('HH:MM') still to come? */
export function isFutureLocal(date: string, time: string, now = new Date()): boolean {
	const [hours, minutes] = time.split(':').map(Number);
	const at = parseLocalDate(date);
	at.setHours(hours, minutes, 0, 0);
	return at.getTime() > now.getTime();
}

/** A calendar day relative to today: "aujourd'hui", "hier", "il y a 3 semaines", "dans 2 mois". */
export function formatRelativeDay(iso: string, today = new Date()): string {
	const start = new Date(today.getFullYear(), today.getMonth(), today.getDate());
	const days = Math.round((parseLocalDate(iso).getTime() - start.getTime()) / 86_400_000);
	const formatter = new Intl.RelativeTimeFormat(intlLocale(), { numeric: 'auto' });
	const abs = Math.abs(days);
	if (abs < 7) return formatter.format(days, 'day');
	if (abs < 30) return formatter.format(Math.round(days / 7), 'week');
	if (abs < 365) return formatter.format(Math.round(days / 30), 'month');
	return formatter.format(Math.round(days / 365), 'year');
}
