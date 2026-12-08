<script lang="ts">
	import Seo from '$lib/components/app/Seo.svelte';
	import { layoutFromSettings } from '$lib/components/print/layout';
	import PrescriptionSheet from '$lib/components/print/PrescriptionSheet.svelte';
	import { SAMPLE_CONTENT } from '$lib/components/print/sample';
	import { m } from '$lib/paraglide/messages';
	import PrintPage from '../../PrintPage.svelte';

	let { data } = $props();
	const layout = $derived(layoutFromSettings(data.config.settings));
</script>

<Seo title={m.print_test_title()} />

<!-- Calibration: print on plain paper, lay it over a template sheet against the light. -->
<PrintPage {layout} backHref="/settings/print">
	<PrescriptionSheet {layout} content={SAMPLE_CONTENT()} grid outline />
</PrintPage>
