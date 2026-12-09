<script lang="ts">
	import Trash2 from '@lucide/svelte/icons/trash-2';
	import { goto, invalidate } from '$app/navigation';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import VisitEditor from '$lib/components/visits/VisitEditor.svelte';
	import { fromVisit, toRequest } from '$lib/components/visits/visit-form.svelte';
	import { Button } from '$lib/components/ui/button';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();
	const patientHref = $derived(`/patients/${data.patient.id}`);
	let confirmingDelete = $state(false);

	async function remove() {
		try {
			await call(api.DELETE('/api/v1/visits/{id}', { params: { path: { id: data.visit.id } } }));
		} catch (error) {
			toast.error(errorMessage(error));
			throw error;
		}
		toast.success(m.visits_deleted());
		await invalidate('app:patient');
		await goto(patientHref, { replaceState: true });
	}
</script>

<Seo title={m.visits_edit_title()} />

{#key data.visit.id}
	<VisitEditor
		patient={data.patient}
		initial={fromVisit(data.visit)}
		bookedAppointment={data.visit.nextAppointment}
		cancelHref={patientHref}
		onSave={async (values, print) => {
			await call(
				api.PUT('/api/v1/visits/{id}', {
					params: { path: { id: data.visit.id } },
					body: toRequest(values, { version: data.visit.version }),
				}),
			);
			// Printing shows the saved prescription: no toast to follow onto the print page.
			if (!print) toast.success(m.visits_saved());
			await Promise.all([invalidate('app:patient'), invalidate('app:visit')]);
			await goto(print ? `/print/prescription/${data.visit.id}` : patientHref, { replaceState: true });
		}}
	>
		{#snippet actions()}
			<Button
				variant="ghost"
				size="icon"
				aria-label={m.visits_delete()}
				title={m.visits_delete()}
				onclick={() => (confirmingDelete = true)}
			>
				<Trash2 />
			</Button>
		{/snippet}
	</VisitEditor>
{/key}

<ConfirmDialog
	bind:open={confirmingDelete}
	title={m.visits_delete_title()}
	description={m.visits_delete_body()}
	confirmLabel={m.common_delete()}
	onConfirm={remove}
/>
