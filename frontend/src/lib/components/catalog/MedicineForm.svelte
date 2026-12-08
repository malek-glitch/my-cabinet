<script lang="ts">
	import { api, call } from '$lib/api/client';
	import type { MedicineTemplate } from '$lib/catalog/catalog.svelte';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { m } from '$lib/paraglide/messages';
	import EntryDialog from './EntryDialog.svelte';
	import { medicineSchema, withShortcut } from './schemas';

	/** Render inside {#key}: the form starts from `entry` (null = new). */
	let {
		open = $bindable(false),
		entry,
		onsaved,
	}: { open?: boolean; entry: MedicineTemplate | null; onsaved: () => Promise<void> } = $props();

	// svelte-ignore state_referenced_locally
	const initial = {
		name: entry?.name ?? '',
		defaultDosage: entry?.defaultDosage ?? '',
		defaultDuration: entry?.defaultDuration ?? '',
		shortcut: entry?.shortcut ?? '',
	};
	const form = createForm({
		schema: medicineSchema,
		initial,
		onSubmit: async (values) => {
			const body = withShortcut(values);
			if (entry) await call(api.PUT('/api/v1/catalog/medicines/{id}', { params: { path: { id: entry.id } }, body }));
			else await call(api.POST('/api/v1/catalog/medicines', { body }));
			open = false;
			await onsaved();
		},
	});
</script>

<EntryDialog
	bind:open
	title={entry ? m.catalog_edit_medicine() : m.catalog_new_medicine()}
	formError={form.formError}
	submitting={form.submitting}
	onsubmit={form.submit}
>
	<Field.Group>
		<Field.Field data-invalid={!!form.errors.name}>
			<Field.Label for="medicine-name">{m.visits_medicine()}</Field.Label>
			<Input id="medicine-name" bind:value={form.values.name} aria-invalid={!!form.errors.name} autocomplete="off" />
			<Field.Error errors={form.fieldErrors('name')} />
		</Field.Field>
		<div class="grid gap-4 sm:grid-cols-[2fr_1fr]">
			<Field.Field data-invalid={!!form.errors.defaultDosage}>
				<Field.Label for="medicine-dosage">{m.catalog_default_dosage()}</Field.Label>
				<Input id="medicine-dosage" bind:value={form.values.defaultDosage} autocomplete="off" />
				<Field.Error errors={form.fieldErrors('defaultDosage')} />
			</Field.Field>
			<Field.Field data-invalid={!!form.errors.defaultDuration}>
				<Field.Label for="medicine-duration">{m.catalog_default_duration()}</Field.Label>
				<Input id="medicine-duration" bind:value={form.values.defaultDuration} autocomplete="off" />
				<Field.Error errors={form.fieldErrors('defaultDuration')} />
			</Field.Field>
		</div>
		<Field.Field data-invalid={!!form.errors.shortcut}>
			<Field.Label for="medicine-shortcut">{m.catalog_shortcut()}</Field.Label>
			<Input
				id="medicine-shortcut"
				class="w-40 font-mono"
				bind:value={form.values.shortcut}
				aria-invalid={!!form.errors.shortcut}
				autocomplete="off"
			/>
			<Field.Description>{m.catalog_shortcut_hint()}</Field.Description>
			<Field.Error errors={form.fieldErrors('shortcut')} />
		</Field.Field>
	</Field.Group>
</EntryDialog>
