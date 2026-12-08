import { api, call } from '$lib/api/client';
import type { components } from '$lib/api/schema';

export type Catalog = components['schemas']['CatalogResponse'];
export type ActTemplate = components['schemas']['ActTemplateResponse'];
export type MedicineTemplate = components['schemas']['MedicineTemplateResponse'];
export type PrescriptionKit = components['schemas']['PrescriptionKitResponse'];

/**
 * The autocomplete catalog, fetched once per app load and kept in memory: suggestions are
 * computed locally on every keystroke. Refreshed after a session is saved (it may have taught
 * the catalog something) and after edits under Settings → Catalogue.
 */
class CatalogStore {
	acts = $state<ActTemplate[]>([]);
	medicines = $state<MedicineTemplate[]>([]);
	kits = $state<PrescriptionKit[]>([]);
	loaded = $state(false);
	#pending: Promise<void> | null = null;

	/** Loads the catalog if it isn't loaded yet; concurrent callers share one request. */
	ensure(): Promise<void> {
		if (this.loaded) return Promise.resolve();
		return (this.#pending ??= this.refresh().finally(() => (this.#pending = null)));
	}

	async refresh(): Promise<void> {
		const catalog = await call(api.GET('/api/v1/catalog'));
		this.acts = catalog.acts;
		this.medicines = catalog.medicines;
		this.kits = catalog.kits;
		this.loaded = true;
	}

	/** Refresh in the background; the editor keeps working with what it has. */
	refreshSoon() {
		void this.refresh().catch(() => undefined);
	}
}

export const catalog = new CatalogStore();
