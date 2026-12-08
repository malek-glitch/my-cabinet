<script lang="ts">
	import { goto, invalidate } from '$app/navigation';
	import { page } from '$app/state';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import PageHeader from '$lib/components/app/PageHeader.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import PatientFields from '$lib/components/patients/PatientFields.svelte';
	import { emptyPatient, patientSchema, toRequest } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import { createForm } from '$lib/forms/form.svelte';
	import { m } from '$lib/paraglide/messages';

	// "Create « q »" from an empty search pre-fills the name.
	const form = createForm({
		schema: patientSchema,
		initial: { ...emptyPatient(), lastName: page.url.searchParams.get('lastName') ?? '' },
		onSubmit: async (values) => {
			const patient = await call(api.POST('/api/v1/patients', { body: toRequest(values) }));
			toast.success(m.patients_created());
			await invalidate('app:patients');
			await goto(`/patients/${patient.id}`, { replaceState: true });
		},
	});
</script>

<Seo title={m.patients_new()} />

<PageHeader title={m.patients_new()} />

<Card.Root class="max-w-3xl">
	<Card.Content>
		<form onsubmit={form.submit} novalidate class="space-y-6">
			<FormAlert message={form.formError} />
			<PatientFields {form} idPrefix="new-patient" autofocus />
			<div class="flex justify-end gap-2">
				<Button variant="outline" href="/patients">{m.common_cancel()}</Button>
				<SubmitButton busy={form.submitting}>{m.common_create()}</SubmitButton>
			</div>
		</form>
	</Card.Content>
</Card.Root>
