import { describe, expect, it } from 'vitest';
import { addDays, endTime, isIsoDate, timePart, weekDays, weekStart } from './agenda';

describe('agenda dates', () => {
	it('reads wall-clock times', () => {
		expect(timePart('2026-12-08T09:30:00')).toBe('09:30');
		expect(endTime('2026-12-08T09:30:00', 45)).toBe('10:15');
		expect(endTime('2026-12-08T23:30', 60)).toBe('00:30');
	});

	it('walks days across months and years', () => {
		expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
		expect(addDays('2026-03-01', -1)).toBe('2026-02-28');
	});

	it('starts weeks on Monday', () => {
		expect(weekStart('2026-12-08')).toBe('2026-12-07'); // Tuesday
		expect(weekStart('2026-12-13')).toBe('2026-12-07'); // Sunday
		expect(weekStart('2026-12-07')).toBe('2026-12-07');
		expect(weekDays('2026-12-08')).toHaveLength(7);
		expect(weekDays('2026-12-08')[6]).toBe('2026-12-13');
	});

	it('validates ISO dates', () => {
		expect(isIsoDate('2026-12-08')).toBe(true);
		expect(isIsoDate('08/12/2026')).toBe(false);
		expect(isIsoDate(null)).toBe(false);
	});
});
