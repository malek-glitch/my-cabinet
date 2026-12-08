/**
 * Suggestion ranking for the autocomplete fields. Runs in the browser on the whole catalog
 * (a few hundred entries), so every keystroke answers instantly.
 *
 * Order: exact shortcut, then shortcut prefix, then a label word starting with the query,
 * then the query anywhere in the label; ties go to the most used, then alphabetical.
 * Accents and case are ignored ("detar" finds "Détartrage").
 */
export interface Matchable {
	label: string;
	shortcut?: string | null;
	usageCount?: number;
}

export const fold = (value: string) =>
	value
		.normalize('NFD')
		.replace(/\p{Mn}+/gu, '')
		.toLowerCase()
		.trim();

function score(entry: Matchable, query: string): number {
	const shortcut = entry.shortcut ? fold(entry.shortcut) : '';
	if (shortcut && shortcut === query) return 0;
	if (shortcut && shortcut.startsWith(query)) return 1;
	const label = fold(entry.label);
	if (label.startsWith(query)) return 2;
	if (label.split(/[\s,'’()-]+/).some((word) => word.startsWith(query))) return 3;
	if (label.includes(query)) return 4;
	return -1;
}

export function rank<T extends Matchable>(entries: T[], rawQuery: string, limit = 8): T[] {
	const query = fold(rawQuery);
	if (!query) return [];
	return entries
		.map((entry) => ({ entry, score: score(entry, query) }))
		.filter((match) => match.score >= 0)
		.sort(
			(a, b) =>
				a.score - b.score ||
				(b.entry.usageCount ?? 0) - (a.entry.usageCount ?? 0) ||
				a.entry.label.localeCompare(b.entry.label, 'fr'),
		)
		.slice(0, limit)
		.map((match) => match.entry);
}

/** The entry whose shortcut is exactly the query, for Tab expansion. */
export function exactShortcut<T extends Matchable>(entries: T[], rawQuery: string): T | undefined {
	const query = fold(rawQuery);
	return query ? entries.find((entry) => entry.shortcut && fold(entry.shortcut) === query) : undefined;
}
