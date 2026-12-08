<script lang="ts">
	import Plus from '@lucide/svelte/icons/plus';
	import X from '@lucide/svelte/icons/x';
	import { api, call } from '$lib/api/client';
	import { catalog, type PrescriptionKit } from '$lib/catalog/catalog.svelte';
	import { rank } from '$lib/catalog/match';
	import { Button } from '$lib/components/ui/button';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { m } from '$lib/paraglide/messages';
	import AutocompleteInput from './AutocompleteInput.svelte';
	import EntryDialog from './EntryDialog.svelte';
	import { kitSchema, withShortcut } from './schemas';

	/** Render inside {#key}: the form starts from `entry` (null = new). */
	let {
		open = $bindable(false),
		entry,
		onsaved,
	}: { open?: boolean; entry: PrescriptionKit | null; onsaved: () => Promise<void> } = $props();

	const emptyRow = () => ({ medicine: '', dosage: '', duration: '' });
	// svelte-ignore state_referenced_locally
	const initial = {
		name: entry?.name ?? '',
		shortcut: entry?.shortcut ?? '',
		items: entry?.items.map((item) => ({ ...item })) ?? [emptyRow()],
	};
	const form = createForm({
		schema: kitSchema,
		initial,
		onSubmit: async (values) => {
			const body = withShortcut(values);
			if (entry) await call(api.PUT('/api/v1/catalog/kits/{id}', { params: { path: { id: entry.id } }, body }));
			else await call(api.POST('/api/v1/catalog/kits', { body }));
			open = false;
			await onsaved();
		},
	});

	const suggestMedicines = (query: string) =>
		rank(
			catalog.medicines.map((medicine) => ({ ...medicine, label: medicine.name })),
			query,
		).map((medicine) => ({
			id: medicine.id,
			label: medicine.name,
			shortcut: medicine.shortcut,
			detail: [medicine.defaultDosage, medicine.defaultDuration].filter(Boolean).join(' — '),
		}));

	function pick(index: number, id: string) {
		const medicine = catalog.medicines.find((entry) => entry.id === id);
		if (!medicine) return;
		form.values.items[index] = {
			medicine: medicine.name,
			dosage: medicine.defaultDosage,
			duration: medicine.defaultDuration,
		};
	}
</script>

<EntryDialog
	bind:open
	wide
	title={entry ? m.catalog_edit_kit() : m.catalog_new_kit()}
	formError={form.formError}
	submitting={form.submitting}
	onsubmit={form.submit}
>
	<Field.Group>
		<div class="grid gap-4 sm:grid-cols-[1fr_10rem]">
			<Field.Field data-invalid={!!form.errors.name}>
				<Field.Label for="kit-name">{m.catalog_kit_name()}</Field.Label>
				<Input id="kit-name" bind:value={form.values.name} aria-invalid={!!form.errors.name} autocomplete="off" />
				<Field.Error errors={form.fieldErrors('name')} />
			</Field.Field>
			<Field.Field data-invalid={!!form.errors.shortcut}>
				<Field.Label for="kit-shortcut">{m.catalog_shortcut()}</Field.Label>
				<Input
					id="kit-shortcut"
					class="font-mono"
					bind:value={form.values.shortcut}
					aria-invalid={!!form.errors.shortcut}
					autocomplete="off"
				/>
				<Field.Error errors={form.fieldErrors('shortcut')} />
			</Field.Field>
		</div>
		<fieldset class="space-y-2">
			<legend class="mb-2 text-sm font-medium">{m.catalog_kit_items()}</legend>
			{#each form.values.items as row, index (row)}
				<div class="grid grid-cols-[minmax(0,2fr)_minmax(0,2fr)_minmax(0,1fr)_2.25rem] gap-2">
					<AutocompleteInput
						bind:value={row.medicine}
						suggest={suggestMedicines}
						onpick={(suggestion) => pick(index, suggestion.id)}
						placeholder={m.visits_medicine()}
						aria-label={m.visits_medicine_row({ row: index + 1 })}
					/>
					<Input
						bind:value={row.dosage}
						placeholder={m.visits_dosage()}
						aria-label={m.visits_dosage_row({ row: index + 1 })}
					/>
					<Input
						bind:value={row.duration}
						placeholder={m.visits_duration()}
						aria-label={m.visits_duration_row({ row: index + 1 })}
					/>
					<Button
						type="button"
						variant="ghost"
						size="icon"
						aria-label={m.visits_remove_row()}
						onclick={() => form.values.items.splice(index, 1)}
					>
						<X />
					</Button>
				</div>
			{/each}
			{#if form.errors.items}<p class="text-sm text-destructive">{form.errors.items}</p>{/if}
			<Button type="button" variant="outline" size="sm" onclick={() => form.values.items.push(emptyRow())}>
				<Plus />{m.visits_add_item()}
			</Button>
		</fieldset>
	</Field.Group>
</EntryDialog>
