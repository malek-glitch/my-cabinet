<script lang="ts">
	import { tick } from 'svelte';
	import { m } from '$lib/paraglide/messages';
	import { PAPER, type PrintLayout, type SheetContent } from './layout';

	let {
		layout,
		content,
		grid = false,
		outline = false,
	}: {
		layout: PrintLayout;
		content: SheetContent;
		/** A millimetre grid, to lay a test print over a template sheet. */
		grid?: boolean;
		/** Dashed outlines of the three zones (on screen only). */
		outline?: boolean;
	} = $props();

	const MIN_FONT = 7;
	const paper = $derived(PAPER[layout.paper]);

	/** Shrinks the text until the medicines fit their block. */
	let fontSize = $state(11);
	let body = $state<HTMLElement>();
	$effect(() => {
		// Re-fit whenever the content or the layout changes.
		void [content.items, layout.fontSize, layout.bodyWidth, layout.bodyHeight];
		fontSize = layout.fontSize;
		void fit();
	});

	async function fit() {
		await tick();
		while (body && body.scrollHeight > body.clientHeight + 1 && fontSize > MIN_FONT) {
			fontSize = Math.max(MIN_FONT, fontSize - 0.5);
			await tick();
		}
	}

	const mm = (value: number) => `${value}mm`;
</script>

<div
	class="sheet relative overflow-hidden bg-white text-black"
	style:width={mm(paper.width)}
	style:height={mm(paper.height)}
	style:font-size="{fontSize}pt"
>
	{#if grid}
		<div class="grid-overlay pointer-events-none absolute inset-0" aria-hidden="true"></div>
		{#each { length: Math.floor(paper.height / 10) } as _, index (index)}
			<span class="absolute start-0.5 text-[6pt] text-sky-700" style:top={mm((index + 1) * 10 - 2.5)}
				>{(index + 1) * 10}</span
			>
		{/each}
	{/if}

	<div
		class="absolute font-semibold whitespace-nowrap"
		class:zone={outline}
		style:top={mm(layout.nameTop)}
		style:left={mm(layout.nameLeft)}
	>
		{content.patientName}{#if layout.showAge && content.age !== null}<span class="font-normal">
				&nbsp;({m.patients_age({ count: content.age })})</span
			>{/if}
	</div>

	<div
		class="absolute whitespace-nowrap"
		class:zone={outline}
		style:top={mm(layout.dateTop)}
		style:left={mm(layout.dateLeft)}
	>
		{content.date}
	</div>

	<ol
		bind:this={body}
		class="absolute space-y-[0.9em] overflow-hidden"
		class:zone={outline}
		style:top={mm(layout.bodyTop)}
		style:left={mm(layout.bodyLeft)}
		style:width={mm(layout.bodyWidth)}
		style:height={mm(layout.bodyHeight)}
	>
		{#each content.items as item, index (index)}
			<li class="flex gap-[0.6em]">
				<span class="tabular-nums">{index + 1}.</span>
				<div class="min-w-0">
					<p class="font-semibold break-words">{item.medicine}</p>
					{#if item.dosage || item.duration}
						<p class="break-words">
							{item.dosage}{#if item.dosage && item.duration}&nbsp;—&nbsp;{/if}{item.duration}
						</p>
					{/if}
				</div>
			</li>
		{/each}
	</ol>
</div>

<style>
	.sheet {
		font-family: 'Helvetica Neue', Arial, sans-serif;
		line-height: 1.3;
		/* Physical positions: the template is printed on paper, it doesn't mirror. */
		direction: ltr;
	}
	.zone {
		outline: 1px dashed rgb(14 165 233 / 0.7);
		outline-offset: 1px;
	}
	.grid-overlay {
		background-image:
			linear-gradient(to right, rgb(14 165 233 / 0.35) 1px, transparent 1px),
			linear-gradient(to bottom, rgb(14 165 233 / 0.35) 1px, transparent 1px),
			linear-gradient(to right, rgb(14 165 233 / 0.12) 1px, transparent 1px),
			linear-gradient(to bottom, rgb(14 165 233 / 0.12) 1px, transparent 1px);
		background-size:
			10mm 10mm,
			10mm 10mm,
			1mm 1mm,
			1mm 1mm;
	}
</style>
