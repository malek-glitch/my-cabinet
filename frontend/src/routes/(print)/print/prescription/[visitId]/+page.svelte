<script lang="ts">
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client';
	import Seo from '$lib/components/app/Seo.svelte';
	import { fullName } from '$lib/components/patients/schema';
	import { layoutFromSettings, type SheetContent } from '$lib/components/print/layout';
	import PrescriptionSheet from '$lib/components/print/PrescriptionSheet.svelte';
	import * as Empty from '$lib/components/ui/empty';
	import { ageInYears, formatLocalDate } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import PrintPage from '../../../PrintPage.svelte';

	let { data } = $props();

	const layout = $derived(layoutFromSettings(data.config.settings));
	const backHref = $derived(`/patients/${data.patient.id}`);
	const content = $derived<SheetContent>({
		patientName: fullName(data.patient),
		age: data.patient.birthDate ? ageInYears(data.patient.birthDate, new Date(data.visit.date)) : null,
		date: formatLocalDate(data.visit.date, { dateStyle: 'short' }),
		items: data.visit.prescription?.items ?? [],
	});

	function recordPrint() {
		void api.POST('/api/v1/visits/{id}/prescription/printed', { params: { path: { id: data.visit.id } } });
	}
</script>

<Seo title={m.visits_print()} />

{#if data.visit.prescription}
	<PrintPage {layout} {backHref} onPrint={recordPrint} onAfterPrint={() => goto(backHref, { replaceState: true })}>
		<PrescriptionSheet {layout} {content} />
	</PrintPage>
{:else}
	<Empty.Root class="m-6 border border-dashed bg-background">
		<Empty.Header>
			<Empty.Title>{m.print_no_prescription()}</Empty.Title>
		</Empty.Header>
	</Empty.Root>
{/if}
