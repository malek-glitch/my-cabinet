import { redirect } from '@sveltejs/kit';
import { session } from '$lib/auth/session.svelte';
import { loginUrl } from '$lib/navigation';
import type { LayoutLoad } from './$types';

// Print views: signed in, browser-only, and no app shell around the sheet.
export const ssr = false;

export const load = (async ({ url }) => {
	await session.init();
	if (!session.isAuthenticated) redirect(307, loginUrl(url));
}) satisfies LayoutLoad;
