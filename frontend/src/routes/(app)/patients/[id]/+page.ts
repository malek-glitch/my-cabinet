import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

export const load = (async ({ params, depends }) => {
	depends('app:patient');
	const path = { params: { path: { id: params.id } } };
	const byPatient = { params: { path: { patientId: params.id } } };
	const [patient, visits, upcoming] = await Promise.all([
		callForPage(api.GET('/api/v1/patients/{id}', path)),
		callForPage(api.GET('/api/v1/patients/{patientId}/visits', byPatient)),
		callForPage(api.GET('/api/v1/patients/{patientId}/appointments', byPatient)),
	]);
	return { patient, visits, upcoming };
}) satisfies PageLoad;
