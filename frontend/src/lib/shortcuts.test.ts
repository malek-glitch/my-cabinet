import { describe, expect, it } from 'vitest';
import { shortcutFor } from './shortcuts';

const key = (key: string, extra: Partial<Parameters<typeof shortcutFor>[0]> = {}) => ({
	key,
	ctrlKey: false,
	metaKey: false,
	altKey: false,
	defaultPrevented: false,
	target: null,
	...extra,
});

describe('shortcuts', () => {
	it('maps / and n outside of fields', () => {
		expect(shortcutFor(key('/'))).toBe('search');
		expect(shortcutFor(key('N'))).toBe('new-patient');
		expect(shortcutFor(key('x'))).toBeNull();
	});

	it('ignores keys typed into fields, with modifiers, or under a dialog', () => {
		expect(shortcutFor(key('n', { target: { tagName: 'INPUT' } as unknown as EventTarget }))).toBeNull();
		expect(shortcutFor(key('n', { target: { isContentEditable: true } as unknown as EventTarget }))).toBeNull();
		expect(shortcutFor(key('n', { ctrlKey: true }))).toBeNull();
		expect(shortcutFor(key('/'), true)).toBeNull();
	});
});
