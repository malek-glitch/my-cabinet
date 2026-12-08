import { describe, expect, it } from 'vitest';
import { formPath } from './visit-form.svelte';

describe('formPath', () => {
	it('maps API field names onto editor paths', () => {
		expect(formPath('acts[1].teeth')).toBe('acts.1.teeth');
		expect(formPath('prescription.items[0].medicine')).toBe('items.0.medicine');
		expect(formPath('prescription.items')).toBe('items');
		expect(formPath('nextAppointment.startsAt')).toBe('next.date');
		expect(formPath('nextAppointment.reason')).toBe('next.reason');
		expect(formPath('date')).toBe('date');
	});
});
