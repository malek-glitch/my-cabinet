import type { components } from '$lib/api/schema';
import { parseLocalDate, toIsoDate } from '$lib/i18n/format';

export type AgendaEntry = components['schemas']['AgendaEntry'];
export type Appointment = components['schemas']['AppointmentResponse'];
export type AppointmentStatus = Appointment['status'];

/** Appointment times are wall-clock times in the cabinet: 'YYYY-MM-DDTHH:MM[:SS]', no time zone. */
export const datePart = (startsAt: string) => startsAt.slice(0, 10);
export const timePart = (startsAt: string) => startsAt.slice(11, 16);

/** '09:30' + 45 min -> '10:15'. */
export function endTime(startsAt: string, durationMin: number): string {
	const [hours, minutes] = timePart(startsAt).split(':').map(Number);
	const total = hours * 60 + minutes + durationMin;
	const pad = (n: number) => String(n).padStart(2, '0');
	return `${pad(Math.floor(total / 60) % 24)}:${pad(total % 60)}`;
}

export function addDays(iso: string, days: number): string {
	const date = parseLocalDate(iso);
	return toIsoDate(new Date(date.getFullYear(), date.getMonth(), date.getDate() + days));
}

/** The Monday of [iso]'s week. */
export function weekStart(iso: string): string {
	const day = parseLocalDate(iso).getDay(); // 0 = Sunday
	return addDays(iso, day === 0 ? -6 : 1 - day);
}

export const weekDays = (iso: string) => Array.from({ length: 7 }, (_, i) => addDays(weekStart(iso), i));

export function isIsoDate(value: string | null): value is string {
	return !!value && /^\d{4}-\d{2}-\d{2}$/.test(value) && !Number.isNaN(parseLocalDate(value).getTime());
}
