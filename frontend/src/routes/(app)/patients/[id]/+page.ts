import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

export const load = (async ({ params, depends }) => {
	depends('app:patient');
	const patient = await callForPage(api.GET('/api/v1/patients/{id}', { params: { path: { id: params.id } } }));
	return { patient };
}) satisfies PageLoad;
