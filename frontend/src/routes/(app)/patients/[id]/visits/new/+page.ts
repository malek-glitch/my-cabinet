import { api, callForPage } from '$lib/api/client';
import type { PageLoad } from './$types';

/** `?appointment=<id>`: the agenda appointment this session fulfils. */
export const load = (async ({ params, url }) => {
	const patient = await callForPage(api.GET('/api/v1/patients/{id}', { params: { path: { id: params.id } } }));
	return { patient, appointmentId: url.searchParams.get('appointment') ?? undefined };
}) satisfies PageLoad;
