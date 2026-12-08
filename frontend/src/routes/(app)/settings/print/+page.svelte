<script lang="ts">
	import Printer from '@lucide/svelte/icons/printer';
	import RotateCcw from '@lucide/svelte/icons/rotate-ccw';
	import { goto, invalidate } from '$app/navigation';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import Seo from '$lib/components/app/Seo.svelte';
	import {
		DEFAULT_LAYOUT,
		LAYOUT_NUMBERS,
		PAPER,
		layoutFromSettings,
		settingKey,
		type Paper,
		type PrintLayout,
	} from '$lib/components/print/layout';
	import PrescriptionSheet from '$lib/components/print/PrescriptionSheet.svelte';
	import { SAMPLE_CONTENT } from '$lib/components/print/sample';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import { Input } from '$lib/components/ui/input';
	import { Label } from '$lib/components/ui/label';
	import { Spinner } from '$lib/components/ui/spinner';
	import { Switch } from '$lib/components/ui/switch';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();

	const saved = $derived(layoutFromSettings(data.config.settings));
	// svelte-ignore state_referenced_locally
	let layout = $state<PrintLayout>({ ...layoutFromSettings(data.config.settings) });
	let saving = $state(false);

	const dirty = $derived(JSON.stringify(layout) !== JSON.stringify(saved));
	const sample = SAMPLE_CONTENT();

	/** The preview, scaled to the column (1 mm ≈ 3.78 CSS px). */
	const PREVIEW_WIDTH_PX = 360;
	const scale = $derived(PREVIEW_WIDTH_PX / (PAPER[layout.paper].width * 3.7795));

	const groups: { title: () => string; fields: { key: (typeof LAYOUT_NUMBERS)[number]; label: () => string }[] }[] = [
		{
			title: m.print_zone_name,
			fields: [
				{ key: 'nameTop', label: m.print_top },
				{ key: 'nameLeft', label: m.print_left },
			],
		},
		{
			title: m.print_zone_date,
			fields: [
				{ key: 'dateTop', label: m.print_top },
				{ key: 'dateLeft', label: m.print_left },
			],
		},
		{
			title: m.print_zone_body,
			fields: [
				{ key: 'bodyTop', label: m.print_top },
				{ key: 'bodyLeft', label: m.print_left },
				{ key: 'bodyWidth', label: m.print_width },
				{ key: 'bodyHeight', label: m.print_height },
			],
		},
	];

	async function save() {
		saving = true;
		try {
			const changed = (Object.keys(layout) as (keyof PrintLayout)[]).filter((key) => layout[key] !== saved[key]);
			for (const key of changed) {
				await call(
					api.PUT('/api/v1/admin/settings/{key}', {
						params: { path: { key: settingKey(key) } },
						body: { value: String(layout[key]) },
					}),
				);
			}
			await invalidate('app:config');
			toast.success(m.print_saved());
			return true;
		} catch (error) {
			toast.error(errorMessage(error));
			return false;
		} finally {
			saving = false;
		}
	}

	async function testPrint() {
		if (dirty && !(await save())) return;
		await goto('/print/test');
	}
</script>

<Seo title={m.settings_print()} />

<div class="grid gap-6 lg:grid-cols-[minmax(0,1fr)_auto]">
	<div class="space-y-6">
		<Card.Root>
			<Card.Header>
				<Card.Title>{m.print_title()}</Card.Title>
				<Card.Description>{m.print_subtitle()}</Card.Description>
			</Card.Header>
			<Card.Content class="space-y-6">
				<div class="space-y-2">
					<Label>{m.print_paper()}</Label>
					<div class="flex flex-wrap gap-2">
						{#each [['A5', m.print_paper_a5], ['A4_TOP', m.print_paper_a4_top]] as const as [paper, label] (paper)}
							<Button
								variant={layout.paper === paper ? 'default' : 'outline'}
								size="sm"
								aria-pressed={layout.paper === paper}
								onclick={() => (layout.paper = paper as Paper)}>{label()}</Button
							>
						{/each}
					</div>
				</div>

				{#each groups as group (group)}
					<fieldset class="space-y-2">
						<legend class="text-sm font-medium">{group.title()}</legend>
						<div class="grid grid-cols-2 gap-3 sm:grid-cols-4">
							{#each group.fields as field (field.key)}
								<div class="space-y-1">
									<Label for="print-{field.key}" class="text-xs font-normal text-muted-foreground"
										>{field.label()}</Label
									>
									<div class="relative">
										<Input
											id="print-{field.key}"
											type="number"
											min="0"
											max="297"
											step="1"
											class="pe-10"
											bind:value={layout[field.key]}
										/>
										<span
											class="pointer-events-none absolute end-3 top-1/2 -translate-y-1/2 text-xs text-muted-foreground"
											>mm</span
										>
									</div>
								</div>
							{/each}
						</div>
					</fieldset>
				{/each}

				<div class="flex flex-wrap items-end gap-6">
					<div class="space-y-1">
						<Label for="print-fontSize" class="text-sm">{m.print_font_size()}</Label>
						<div class="relative w-28">
							<Input
								id="print-fontSize"
								type="number"
								min="7"
								max="16"
								step="1"
								class="pe-9"
								bind:value={layout.fontSize}
							/>
							<span class="pointer-events-none absolute end-3 top-1/2 -translate-y-1/2 text-xs text-muted-foreground"
								>pt</span
							>
						</div>
					</div>
					<div class="flex items-center gap-2 pb-2">
						<Switch id="print-showAge" bind:checked={layout.showAge} />
						<Label for="print-showAge">{m.print_show_age()}</Label>
					</div>
				</div>
			</Card.Content>
			<Card.Footer class="flex flex-wrap justify-between gap-2">
				<Button variant="ghost" size="sm" onclick={() => (layout = { ...DEFAULT_LAYOUT })}>
					<RotateCcw />{m.print_defaults()}
				</Button>
				<div class="flex gap-2">
					<Button variant="outline" onclick={testPrint} disabled={saving}><Printer />{m.print_test()}</Button>
					<Button onclick={save} disabled={!dirty || saving}>
						{#if saving}<Spinner />{/if}{m.common_save()}
					</Button>
				</div>
			</Card.Footer>
		</Card.Root>

		<Card.Root>
			<Card.Header>
				<Card.Title class="text-base">{m.print_setup_title()}</Card.Title>
			</Card.Header>
			<Card.Content>
				<ol class="list-decimal space-y-1 ps-5 text-sm text-muted-foreground">
					<li>{m.print_setup_paper({ paper: layout.paper === 'A5' ? 'A5' : 'A4' })}</li>
					<li>{m.print_setup_margins()}</li>
					<li>{m.print_setup_scale()}</li>
					<li>{m.print_setup_headers()}</li>
					<li>{m.print_setup_calibrate()}</li>
				</ol>
			</Card.Content>
		</Card.Root>
	</div>

	<div class="space-y-2">
		<p class="text-sm font-medium">{m.print_preview()}</p>
		<div
			class="overflow-hidden rounded-sm border shadow-sm"
			style:width="{PREVIEW_WIDTH_PX}px"
			style:height="{PAPER[layout.paper].height * 3.7795 * scale}px"
		>
			<div class="origin-top-left" style:transform="scale({scale})">
				<PrescriptionSheet {layout} content={sample} outline />
			</div>
		</div>
	</div>
</div>
