import { describe, expect, it } from 'vitest';
import { toothCounts } from './tooth-counts';

describe('toothCounts', () => {
	it('counts acts per tooth across sessions', () => {
		const counts = toothCounts([{ acts: [{ teeth: '36,37' }, { teeth: '' }] }, { acts: [{ teeth: '36' }] }]);
		expect(counts.get('36')).toBe(2);
		expect(counts.get('37')).toBe(1);
		expect(counts.size).toBe(2);
	});
});
