import { describe, expect, it } from 'vitest';
import { formatTeeth, normalizeTeeth } from './teeth';

describe('teeth', () => {
	it('normalizes FDI numbers like the backend', () => {
		expect(normalizeTeeth('37 36')).toBe('36,37');
		expect(normalizeTeeth(' 11, 21 ')).toBe('11,21');
		expect(normalizeTeeth('85;55;55')).toBe('55,85');
		expect(normalizeTeeth('')).toBe('');
	});

	it('rejects numbers that are not teeth', () => {
		for (const input of ['19', '56', '90', '10', '36 molaire', '3']) expect(normalizeTeeth(input)).toBeNull();
	});

	it('formats for display', () => {
		expect(formatTeeth('36,37')).toBe('36, 37');
		expect(formatTeeth('')).toBe('');
	});
});
