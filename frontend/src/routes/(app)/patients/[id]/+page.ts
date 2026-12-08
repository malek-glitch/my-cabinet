import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

export const load = (async ({ params, depends }) => {
	depends('app:patient');
	const path = { params: { path: { id: params.id } } };
	const [patient, visits] = await Promise.all([
		callForPage(api.GET('/api/v1/patients/{id}', path)),
		callForPage(api.GET('/api/v1/patients/{patientId}/visits', { params: { path: { patientId: params.id } } })),
	]);
	return { patient, visits };
}) satisfies PageLoad;
