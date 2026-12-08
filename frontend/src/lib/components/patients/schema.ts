import { z } from 'zod';
import type { components } from '$lib/api/schema';
import { required } from '$lib/forms/schemas';
import { toIsoDate } from '$lib/i18n/format';
import { m } from '$lib/paraglide/messages';

export type Patient = components['schemas']['PatientResponse'];
export type PatientSummary = components['schemas']['PatientSummary'];

/** Form values are all strings (inputs bind to strings); empty optional fields become null for the API. */
export const patientSchema = z.object({
	lastName: required(100),
	firstName: required(100),
	birthDate: z
		.string()
		.refine((value) => value === '' || value < toIsoDate(new Date()), { error: () => m.validation_past_date() }),
	phone: z
		.string()
		.trim()
		.max(30, { error: () => m.validation_too_long() })
		.regex(/^[0-9 +().-]*$/, { error: () => m.validation_phone() }),
	observations: z
		.string()
		.trim()
		.max(5000, { error: () => m.validation_too_long() }),
});

export type PatientForm = z.infer<typeof patientSchema>;

export const emptyPatient = (): PatientForm => ({
	lastName: '',
	firstName: '',
	birthDate: '',
	phone: '',
	observations: '',
});

export const formFromPatient = (patient: Patient): PatientForm => ({
	lastName: patient.lastName,
	firstName: patient.firstName,
	birthDate: patient.birthDate ?? '',
	phone: patient.phone ?? '',
	observations: patient.observations,
});

export const toRequest = (values: PatientForm) => ({
	...values,
	birthDate: values.birthDate || null,
	phone: values.phone || null,
});

export const fullName = (patient: { lastName: string; firstName: string }) =>
	`${patient.lastName.toUpperCase()} ${patient.firstName}`;
