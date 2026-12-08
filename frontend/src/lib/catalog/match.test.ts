import { describe, expect, it } from 'vitest';
import { exactShortcut, rank } from './match';

const acts = [
	{ label: 'Détartrage', shortcut: 'det', usageCount: 5 },
	{ label: 'Détartrage et polissage', shortcut: 'detp', usageCount: 9 },
	{ label: 'Traitement canalaire, séance 1', shortcut: 'tc1', usageCount: 1 },
	{ label: 'Obturation canalaire', shortcut: 'oc', usageCount: 3 },
	{ label: 'Extraction simple', shortcut: 'ext', usageCount: 0 },
];

describe('rank', () => {
	it('puts the exact shortcut first, even over a more used entry', () => {
		expect(rank(acts, 'det').map((a) => a.label)).toEqual(['Détartrage', 'Détartrage et polissage']);
	});

	it('ignores accents and case', () => {
		expect(rank(acts, 'DETAR')[0].label).toBe('Détartrage et polissage');
	});

	it('matches word starts before substrings, and the most used first', () => {
		expect(rank(acts, 'canal').map((a) => a.label)).toEqual(['Obturation canalaire', 'Traitement canalaire, séance 1']);
		expect(rank(acts, 'simp').map((a) => a.label)).toEqual(['Extraction simple']);
	});

	it('returns nothing for an empty query or no match', () => {
		expect(rank(acts, '  ')).toEqual([]);
		expect(rank(acts, 'zzz')).toEqual([]);
	});

	it('limits the list', () => {
		expect(rank(acts, 'a', 2)).toHaveLength(2);
	});
});

describe('exactShortcut', () => {
	it('finds the entry for a typed shortcut', () => {
		expect(exactShortcut(acts, 'TC1')?.label).toBe('Traitement canalaire, séance 1');
		expect(exactShortcut(acts, 'tc')).toBeUndefined();
	});
});
