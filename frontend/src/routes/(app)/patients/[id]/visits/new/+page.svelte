<script lang="ts">
	import { goto, invalidate } from '$app/navigation';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import Seo from '$lib/components/app/Seo.svelte';
	import VisitEditor from '$lib/components/visits/VisitEditor.svelte';
	import { emptyVisit, toRequest } from '$lib/components/visits/visit-form.svelte';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();
	const patientHref = $derived(`/patients/${data.patient.id}`);
</script>

<Seo title={m.visits_new()} />

<VisitEditor
	patient={data.patient}
	initial={emptyVisit()}
	cancelHref={patientHref}
	onSave={async (values, print) => {
		const saved = await call(
			api.POST('/api/v1/patients/{patientId}/visits', {
				params: { path: { patientId: data.patient.id } },
				body: toRequest(values, { appointmentId: data.appointmentId }),
			}),
		);
		// Printing shows the saved prescription: no toast to follow onto the print page.
		if (!print) toast.success(m.visits_saved());
		await Promise.all([invalidate('app:patient'), invalidate('app:patients')]);
		await goto(print ? `/print/prescription/${saved.visit.id}` : patientHref, { replaceState: true });
	}}
/>
