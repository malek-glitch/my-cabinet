<script lang="ts">
	import { api, call } from '$lib/api/client';
	import type { ActTemplate } from '$lib/catalog/catalog.svelte';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { m } from '$lib/paraglide/messages';
	import EntryDialog from './EntryDialog.svelte';
	import { actSchema, withShortcut } from './schemas';

	/** Render inside {#key}: the form starts from `entry` (null = new). */
	let {
		open = $bindable(false),
		entry,
		onsaved,
	}: { open?: boolean; entry: ActTemplate | null; onsaved: () => Promise<void> } = $props();

	// svelte-ignore state_referenced_locally
	const initial = { label: entry?.label ?? '', shortcut: entry?.shortcut ?? '' };
	const form = createForm({
		schema: actSchema,
		initial,
		onSubmit: async (values) => {
			const body = withShortcut(values);
			if (entry) await call(api.PUT('/api/v1/catalog/acts/{id}', { params: { path: { id: entry.id } }, body }));
			else await call(api.POST('/api/v1/catalog/acts', { body }));
			open = false;
			await onsaved();
		},
	});
</script>

<EntryDialog
	bind:open
	title={entry ? m.catalog_edit_act() : m.catalog_new_act()}
	formError={form.formError}
	submitting={form.submitting}
	onsubmit={form.submit}
>
	<Field.Group>
		<Field.Field data-invalid={!!form.errors.label}>
			<Field.Label for="act-label">{m.catalog_act_label()}</Field.Label>
			<Input id="act-label" bind:value={form.values.label} aria-invalid={!!form.errors.label} autocomplete="off" />
			<Field.Error errors={form.fieldErrors('label')} />
		</Field.Field>
		<Field.Field data-invalid={!!form.errors.shortcut}>
			<Field.Label for="act-shortcut">{m.catalog_shortcut()}</Field.Label>
			<Input
				id="act-shortcut"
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
