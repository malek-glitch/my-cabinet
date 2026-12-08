import { z } from 'zod';
import { ApiError, errorMessage, fieldErrorMessage } from '$lib/api/errors';
import type { components } from '$lib/api/schema';
import { isFutureLocal, isoDateFromToday } from '$lib/i18n/format';
import { m } from '$lib/paraglide/messages';
import { normalizeTeeth } from './teeth';

export type Visit = components['schemas']['VisitResponse'];
export type VisitRequest = components['schemas']['VisitRequest'];

export interface ActRow {
	teeth: string;
	act: string;
}
export interface ItemRow {
	medicine: string;
	dosage: string;
	duration: string;
}
export interface VisitFormValues {
	date: string;
	acts: ActRow[];
	notes: string;
	hasPrescription: boolean;
	items: ItemRow[];
	hasNext: boolean;
	next: { date: string; time: string; durationMin: number; reason: string };
}

export const emptyAct = (): ActRow => ({ teeth: '', act: '' });
export const emptyItem = (): ItemRow => ({ medicine: '', dosage: '', duration: '' });

const text = (max: number) => z.string().max(max, { error: () => m.validation_too_long() });
const requiredText = (max: number) =>
	text(max).refine((v) => v.trim() !== '', { error: () => m.validation_required() });

/** Rows left completely empty are dropped before validation (see clean()), so they never block saving. */
const schema = z
	.object({
		date: z.string().min(1, { error: () => m.validation_required() }),
		acts: z
			.array(
				z.object({
					teeth: text(60).refine((v) => normalizeTeeth(v) !== null, { error: () => m.validation_teeth() }),
					act: requiredText(300),
				}),
			)
			.min(1, { error: () => m.visits_validation_no_act() }),
		notes: text(2000),
		hasPrescription: z.boolean(),
		items: z.array(z.object({ medicine: requiredText(200), dosage: text(200), duration: text(100) })),
		hasNext: z.boolean(),
		next: z.object({ date: z.string(), time: z.string(), durationMin: z.number(), reason: text(200) }),
	})
	.superRefine((values, ctx) => {
		if (values.hasPrescription && values.items.length === 0) {
			ctx.addIssue({ code: 'custom', path: ['items'], message: m.visits_validation_no_item() });
		}
		if (values.hasNext) {
			if (!values.next.date) ctx.addIssue({ code: 'custom', path: ['next', 'date'], message: m.validation_required() });
			if (!values.next.time) ctx.addIssue({ code: 'custom', path: ['next', 'time'], message: m.validation_required() });
			if (values.next.date && values.next.time && !isFutureLocal(values.next.date, values.next.time)) {
				ctx.addIssue({ code: 'custom', path: ['next', 'date'], message: m.validation_future() });
			}
		}
	});

const isBlankAct = (row: ActRow) => !row.teeth.trim() && !row.act.trim();
const isBlankItem = (row: ItemRow) => !row.medicine.trim() && !row.dosage.trim() && !row.duration.trim();

function clean(values: VisitFormValues): VisitFormValues {
	return {
		...values,
		acts: values.acts.filter((r) => !isBlankAct(r)),
		items: values.items.filter((r) => !isBlankItem(r)),
	};
}

export function emptyVisit(): VisitFormValues {
	return {
		date: isoDateFromToday({}),
		acts: [emptyAct()],
		notes: '',
		hasPrescription: false,
		items: [emptyItem()],
		hasNext: false,
		next: { date: '', time: '09:00', durationMin: 30, reason: '' },
	};
}

export function fromVisit(visit: Visit): VisitFormValues {
	return {
		...emptyVisit(),
		date: visit.date,
		acts: visit.acts.length
			? visit.acts.map((a) => ({ teeth: a.teeth.replaceAll(',', ' '), act: a.act }))
			: [emptyAct()],
		notes: visit.notes,
		hasPrescription: !!visit.prescription,
		items: visit.prescription?.items.map((i) => ({ ...i })) ?? [emptyItem()],
	};
}

export function toRequest(
	values: VisitFormValues,
	extra: { version?: number; appointmentId?: string } = {},
): VisitRequest {
	const v = clean(values);
	return {
		date: v.date,
		acts: v.acts.map((a) => ({ teeth: a.teeth.trim(), act: a.act.trim() })),
		notes: v.notes.trim(),
		prescription: v.hasPrescription ? { items: v.items } : null,
		nextAppointment: v.hasNext
			? { startsAt: `${v.next.date}T${v.next.time}`, durationMin: v.next.durationMin, reason: v.next.reason.trim() }
			: null,
		appointmentId: extra.appointmentId ?? null,
		version: extra.version ?? null,
	};
}

/** API field names ("acts[1].teeth", "nextAppointment.startsAt") -> form paths ("acts.1.teeth", "next.date"). */
export function formPath(apiField: string): string {
	return apiField
		.replace(/\[(\d+)\]/g, '.$1')
		.replace(/^prescription\.items/, 'items')
		.replace(/^prescription$/, 'items')
		.replace(/^nextAppointment\.startsAt$/, 'next.date')
		.replace(/^nextAppointment\./, 'next.');
}

/**
 * The editor's state: values, errors keyed by dotted path, and a submit that validates,
 * drops blank rows and maps API field errors back onto the rows.
 */
export function createVisitForm(initial: VisitFormValues, onSubmit: (request: VisitFormValues) => Promise<void>) {
	const values = $state<VisitFormValues>(structuredClone(initial));
	let errors = $state<Record<string, string>>({});
	let formError = $state<string | null>(null);
	let submitting = $state(false);

	return {
		values,
		get errors() {
			return errors;
		},
		get formError() {
			return formError;
		},
		get submitting() {
			return submitting;
		},
		error: (path: string) => errors[path],
		async submit() {
			if (submitting) return false;
			formError = null;
			const cleaned = clean($state.snapshot(values) as VisitFormValues);
			const result = schema.safeParse(cleaned);
			if (!result.success) {
				const next: Record<string, string> = {};
				for (const issue of result.error.issues) {
					const path = issue.path.join('.');
					next[path] ??= issue.message;
				}
				errors = next;
				// Blank rows were dropped for validation: realign row errors with what's on screen.
				values.acts = cleaned.acts.length ? cleaned.acts : [emptyAct()];
				values.items = cleaned.items.length ? cleaned.items : [emptyItem()];
				return false;
			}
			errors = {};
			submitting = true;
			try {
				await onSubmit(cleaned);
				return true;
			} catch (error) {
				if (error instanceof ApiError && error.hasFieldErrors) {
					values.acts = cleaned.acts;
					values.items = cleaned.items.length ? cleaned.items : [emptyItem()];
					const next: Record<string, string> = {};
					for (const [field, problem] of Object.entries(error.fields))
						next[formPath(field)] = fieldErrorMessage(problem);
					errors = next;
				} else {
					formError = errorMessage(error);
				}
				return false;
			} finally {
				submitting = false;
			}
		},
	};
}

export type VisitForm = ReturnType<typeof createVisitForm>;
