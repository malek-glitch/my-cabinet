import { describe, expect, it } from 'vitest';
import { DEFAULT_LAYOUT, layoutFromSettings } from './layout';

describe('layoutFromSettings', () => {
	it('falls back to defaults for missing or malformed values', () => {
		expect(layoutFromSettings({})).toEqual(DEFAULT_LAYOUT);
		expect(layoutFromSettings({ 'print.paper': 'Letter', 'print.nameTop': 'x' })).toEqual(DEFAULT_LAYOUT);
	});

	it('reads the print settings', () => {
		const layout = layoutFromSettings({ 'print.paper': 'A4_TOP', 'print.bodyTop': 70, 'print.showAge': false });
		expect(layout.paper).toBe('A4_TOP');
		expect(layout.bodyTop).toBe(70);
		expect(layout.showAge).toBe(false);
	});
});
