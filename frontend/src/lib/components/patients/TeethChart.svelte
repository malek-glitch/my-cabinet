<script lang="ts">
	import { m } from '$lib/paraglide/messages';
	import { cn } from '$lib/utils';

	/**
	 * The permanent dentition in FDI order, as the dentist sees the patient: upper jaw
	 * 18→11 | 21→28, lower jaw 48→41 | 31→38. Treated teeth are tinted by how often; a click
	 * selects a tooth (to filter the history). Primary teeth that were treated are listed below.
	 */
	let { counts, selected = $bindable(null) }: { counts: Map<string, number>; selected?: string | null } = $props();

	const range = (quadrant: number, reverse: boolean) => {
		const teeth = Array.from({ length: 8 }, (_, i) => `${quadrant}${i + 1}`);
		return reverse ? teeth.reverse() : teeth;
	};
	const UPPER = [...range(1, true), ...range(2, false)];
	const LOWER = [...range(4, true), ...range(3, false)];
	const primary = $derived([...counts.keys()].filter((t) => Number(t[0]) >= 5).sort());

	function toggle(tooth: string) {
		selected = selected === tooth ? null : tooth;
	}
</script>

{#snippet toothButton(tooth: string)}
	{@const count = counts.get(tooth) ?? 0}
	<button
		type="button"
		class={cn(
			'h-8 rounded-sm border text-[11px] tabular-nums transition-colors',
			count === 0 && 'border-dashed text-muted-foreground/60',
			count > 0 && 'border-primary/40 bg-primary/15 font-semibold text-primary-strong hover:bg-primary/25',
			count > 2 && 'bg-primary/30',
			selected === tooth && 'bg-primary text-primary-foreground ring-2 ring-ring ring-offset-1 ring-offset-background',
		)}
		disabled={count === 0}
		aria-pressed={selected === tooth}
		title={count ? m.patients_tooth_title({ tooth, count }) : tooth}
		onclick={() => toggle(tooth)}
	>
		{tooth}
	</button>
{/snippet}

<!-- Physical layout: the jaw doesn't mirror in right-to-left languages. -->
<div class="space-y-1" dir="ltr">
	<div class="grid grid-cols-16 gap-0.5">
		{#each UPPER as tooth, index (tooth)}
			<div class={cn(index === 8 && 'border-s border-foreground/30 ps-0.5')}>{@render toothButton(tooth)}</div>
		{/each}
	</div>
	<div class="border-t border-foreground/30"></div>
	<div class="grid grid-cols-16 gap-0.5">
		{#each LOWER as tooth, index (tooth)}
			<div class={cn(index === 8 && 'border-s border-foreground/30 ps-0.5')}>{@render toothButton(tooth)}</div>
		{/each}
	</div>
	{#if primary.length}
		<div class="flex flex-wrap items-center gap-1 pt-2">
			<span class="text-xs text-muted-foreground">{m.patients_primary_teeth()}</span>
			{#each primary as tooth (tooth)}<div class="w-9">{@render toothButton(tooth)}</div>{/each}
		</div>
	{/if}
</div>
