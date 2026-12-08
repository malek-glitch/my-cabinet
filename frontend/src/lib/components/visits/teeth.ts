/**
 * FDI tooth numbers, mirroring the backend's Teeth.kt (which stays the source of truth):
 * permanent 11–18, 21–28, 31–38, 41–48; primary 51–55, 61–65, 71–75, 81–85.
 */
export function isTooth(number: number): boolean {
	const quadrant = Math.floor(number / 10);
	const position = number % 10;
	if (quadrant >= 1 && quadrant <= 4) return position >= 1 && position <= 8;
	if (quadrant >= 5 && quadrant <= 8) return position >= 1 && position <= 5;
	return false;
}

/** "37 36" -> "36,37"; null when something isn't a tooth number. */
export function normalizeTeeth(input: string): string | null {
	const parts = input
		.trim()
		.split(/[\s,;/+-]+/)
		.filter(Boolean);
	const numbers: number[] = [];
	for (const part of parts) {
		if (!/^\d+$/.test(part) || !isTooth(Number(part))) return null;
		numbers.push(Number(part));
	}
	return [...new Set(numbers)].sort((a, b) => a - b).join(',');
}

/** "36,37" -> "36, 37" for display. */
export const formatTeeth = (teeth: string) => teeth.split(',').filter(Boolean).join(', ');
