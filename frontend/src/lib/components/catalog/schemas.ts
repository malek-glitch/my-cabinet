import { z } from 'zod';
import { required } from '$lib/forms/schemas';
import { m } from '$lib/paraglide/messages';

const optional = (max: number) =>
	z
		.string()
		.trim()
		.max(max, { error: () => m.validation_too_long() });

/** One word of letters and digits, like the backend's rule. */
export const shortcut = () => optional(20).regex(/^[\p{L}\p{N}]*$/u, { error: () => m.validation_shortcut() });

export const actSchema = z.object({ label: required(300), shortcut: shortcut() });

export const medicineSchema = z.object({
	name: required(200),
	defaultDosage: optional(200),
	defaultDuration: optional(100),
	shortcut: shortcut(),
});

export const kitSchema = z.object({
	name: required(100),
	shortcut: shortcut(),
	items: z
		.array(z.object({ medicine: optional(200), dosage: optional(200), duration: optional(100) }))
		.transform((items) => items.filter((item) => item.medicine !== ''))
		.refine((items) => items.length > 0, { error: () => m.catalog_kit_no_items() }),
});

/** Empty shortcut -> null for the API. */
export const withShortcut = <T extends { shortcut: string }>(values: T) => ({
	...values,
	shortcut: values.shortcut || null,
});
