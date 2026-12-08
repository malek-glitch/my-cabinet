import { catalog } from '$lib/catalog/catalog.svelte';
import type { PageLoad } from './$types';

export const load = (async () => {
	await catalog.refresh();
	return {};
}) satisfies PageLoad;
