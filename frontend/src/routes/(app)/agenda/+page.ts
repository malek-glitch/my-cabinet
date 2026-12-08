import { api, callForPage } from '$lib/api/client';
import { isIsoDate, weekDays } from '$lib/components/agenda/agenda';
import { toIsoDate } from '$lib/i18n/format';
import type { PageLoad } from './$types';

/** `?date=YYYY-MM-DD&view=day|week` (today and day by default). */
export const load = (async ({ url, depends }) => {
	depends('app:agenda');
	const param = url.searchParams.get('date');
	const date = isIsoDate(param) ? param : toIsoDate(new Date());
	const view = url.searchParams.get('view') === 'week' ? 'week' : 'day';
	const days = view === 'week' ? weekDays(date) : [date];
	const entries = await callForPage(
		api.GET('/api/v1/appointments', { params: { query: { from: days[0], to: days[days.length - 1] } } }),
	);
	return { date, view, days, entries } as const;
}) satisfies PageLoad;
