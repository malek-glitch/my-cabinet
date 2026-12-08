<script lang="ts">
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import Printer from '@lucide/svelte/icons/printer';
	import type { Snippet } from 'svelte';
	import { onMount } from 'svelte';
	import { Button } from '$lib/components/ui/button';
	import { PAPER, type PrintLayout } from '$lib/components/print/layout';
	import { m } from '$lib/paraglide/messages';

	let {
		layout,
		backHref,
		autoPrint = true,
		onPrint,
		onAfterPrint,
		children,
	}: {
		layout: PrintLayout;
		backHref: string;
		autoPrint?: boolean;
		onPrint?: () => void;
		onAfterPrint?: () => void;
		children: Snippet;
	} = $props();

	function print() {
		onPrint?.();
		window.print();
	}

	// The sheet is the page: exact paper size, no browser margins.
	$effect(() => {
		const style = document.createElement('style');
		style.textContent = `@page { size: ${PAPER[layout.paper].page}; margin: 0; } @media print { html, body { background: #fff !important; } }`;
		document.head.append(style);
		return () => style.remove();
	});

	onMount(() => {
		const after = () => onAfterPrint?.();
		window.addEventListener('afterprint', after);
		if (autoPrint) {
			// Wait for fonts and the shrink-to-fit pass before opening the dialog.
			void document.fonts.ready.then(() => requestAnimationFrame(() => setTimeout(print, 50)));
		}
		return () => window.removeEventListener('afterprint', after);
	});
</script>

<div class="flex flex-wrap items-center justify-between gap-2 border-b bg-background px-4 py-3 print:hidden">
	<Button variant="ghost" href={backHref}><ArrowLeft class="rtl:rotate-180" />{m.common_back()}</Button>
	<p class="hidden text-sm text-muted-foreground md:block">{m.print_hint()}</p>
	<Button onclick={print}><Printer />{m.print_button()}</Button>
</div>

<div class="flex justify-center p-6 print:block print:p-0">
	<div class="shadow-lg print:shadow-none">
		{@render children()}
	</div>
</div>
