import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

export const load = (async ({ params, depends }) => {
	depends('app:visit');
	const detail = await callForPage(api.GET('/api/v1/visits/{id}', { params: { path: { id: params.id } } }));
	// The editor shows the patient's observations: those come with the full file.
	const patient = await callForPage(api.GET('/api/v1/patients/{id}', { params: { path: { id: detail.patient.id } } }));
	return { visit: detail.visit, patient };
}) satisfies PageLoad;
