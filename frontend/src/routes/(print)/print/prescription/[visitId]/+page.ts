import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

export const load = (async ({ params }) => {
	const detail = await callForPage(api.GET('/api/v1/visits/{id}', { params: { path: { id: params.visitId } } }));
	return detail;
}) satisfies PageLoad;
