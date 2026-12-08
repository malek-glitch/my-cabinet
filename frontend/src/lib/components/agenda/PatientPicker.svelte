<script lang="ts">
	import X from '@lucide/svelte/icons/x';
	import { api } from '$lib/api/client';
	import AutocompleteInput, { type Suggestion } from '$lib/components/catalog/AutocompleteInput.svelte';
	import { fullName, type PatientSummary } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import { debounce } from '$lib/debounce';
	import { ageInYears } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';

	/** Patients are searched on the server (there can be thousands): a short debounce keeps it snappy. */
	let {
		selected = $bindable(null),
		id,
		invalid = false,
	}: { selected?: PatientSummary | null; id: string; invalid?: boolean } = $props();

	let query = $state('');
	let results = $state<PatientSummary[]>([]);

	const search = debounce(async (value: string) => {
		if (!value.trim()) {
			results = [];
			return;
		}
		const { data } = await api.GET('/api/v1/patients', { params: { query: { q: value, size: 8 } } });
		// Ignore an answer that arrives after the user typed something else.
		if (data && value === query) results = data.items;
	}, 150);

	$effect(() => {
		search(query);
	});

	const suggest = (): Suggestion[] =>
		results.map((patient) => ({
			id: patient.id,
			label: fullName(patient),
			detail: [patient.birthDate ? m.patients_age({ count: ageInYears(patient.birthDate) }) : '', patient.phone ?? '']
				.filter(Boolean)
				.join(' · '),
		}));
</script>

{#if selected}
	<div class="flex h-9 items-center justify-between gap-2 rounded-md border bg-muted/40 px-3 text-sm">
		<span class="truncate font-medium">{fullName(selected)}</span>
		<Button
			variant="ghost"
			size="icon"
			class="size-7"
			aria-label={m.agenda_change_patient()}
			onclick={() => {
				selected = null;
				query = '';
			}}
		>
			<X />
		</Button>
	</div>
{:else}
	<AutocompleteInput
		{id}
		bind:value={query}
		{suggest}
		onpick={(suggestion) => (selected = results.find((patient) => patient.id === suggestion.id) ?? null)}
		placeholder={m.patients_search()}
		aria-invalid={invalid}
	/>
{/if}
