import { formatDate } from '$lib/i18n/format';
import type { SheetContent } from './layout';

/** What the calibration preview and test print show. */
export const SAMPLE_CONTENT = (): SheetContent => ({
	patientName: 'BEN SALAH Hélène',
	age: 34,
	date: formatDate(new Date(), { dateStyle: 'short' }),
	items: [
		{ medicine: 'Amoxicilline 1 g', dosage: '1 comprimé matin et soir', duration: '6 jours' },
		{ medicine: 'Paracétamol 1 g', dosage: '1 comprimé si douleur, 3 par jour au maximum', duration: '3 jours' },
		{ medicine: 'Bain de bouche Eludril', dosage: '3 fois par jour après le brossage', duration: '10 jours' },
	],
});
