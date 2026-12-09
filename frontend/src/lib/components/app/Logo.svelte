<script lang="ts">
	import { cn } from '$lib/utils';
	import ToothMark from './ToothMark.svelte';

	let { name, class: className }: { name: string; class?: string } = $props();
</script>

<span class={cn('inline-flex items-center gap-2 font-semibold tracking-tight', className)}>
	<span
		class="grid size-8 shrink-0 place-items-center rounded-lg bg-white text-primary-strong shadow-sm ring-1 ring-black/5"
	>
		<ToothMark class="size-6" />
	</span>
	<span class="truncate">{name}</span>
</span>
