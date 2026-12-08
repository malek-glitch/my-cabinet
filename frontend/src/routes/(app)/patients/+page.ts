import { api, callForPage } from '$lib/api/client';
import { isIsoDate } from '$lib/components/agenda/agenda';
import { intParam } from '$lib/navigation';
import type { PageLoad } from './$types';

const PAGE_SIZE = 25;

/** The URL holds the search, the birth date filter, the page and the archive view, so results survive reloads. */
export const load = (async ({ url, depends }) => {
	depends('app:patients');
	const q = url.searchParams.get('q')?.trim() ?? '';
	const archived = url.searchParams.get('archived') === 'true';
	const param = url.searchParams.get('birthDate');
	const birthDate = isIsoDate(param) ? param : '';
	const patients = await callForPage(
		api.GET('/api/v1/patients', {
			params: {
				query: {
					q: q || undefined,
					birthDate: birthDate || undefined,
					archived,
					page: intParam(url, 'page'),
					size: PAGE_SIZE,
				},
			},
		}),
	);
	return { patients, q, birthDate, archived };
}) satisfies PageLoad;
