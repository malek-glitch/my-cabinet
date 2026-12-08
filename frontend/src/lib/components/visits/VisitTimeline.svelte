<script lang="ts">
	import CalendarClock from '@lucide/svelte/icons/calendar-clock';
	import ChevronDown from '@lucide/svelte/icons/chevron-down';
	import Pencil from '@lucide/svelte/icons/pencil';
	import Pill from '@lucide/svelte/icons/pill';
	import Printer from '@lucide/svelte/icons/printer';
	import { Badge } from '$lib/components/ui/badge';
	import { Button } from '$lib/components/ui/button';
	import { formatDate, formatDateTime, formatLocalDate, formatRelativeDay } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import { cn } from '$lib/utils';
	import { formatTeeth } from './teeth';
	import type { Visit } from './visit-form.svelte';

	/** `tooth`: only sessions that treated this tooth, with its acts highlighted. */
	let { visits, tooth = null }: { visits: Visit[]; tooth?: string | null } = $props();

	const RECENT = 5;
	let showAll = $state(false);

	const touches = (teeth: string, number: string) => teeth.split(',').includes(number);
	const shown = $derived(tooth ? visits.filter((v) => v.acts.some((a) => touches(a.teeth, tooth))) : visits);
	const visible = $derived(showAll || tooth ? shown : shown.slice(0, RECENT));
</script>

<ol class="space-y-3">
	{#each visible as visit (visit.id)}
		<li class="rounded-lg border bg-card">
			<div class="flex flex-wrap items-center justify-between gap-2 border-b px-4 py-2.5">
				<div class="flex items-baseline gap-2">
					<h3 class="font-medium first-letter:uppercase">{formatLocalDate(visit.date, { dateStyle: 'full' })}</h3>
					<span class="text-xs text-muted-foreground">{formatRelativeDay(visit.date)}</span>
				</div>
				<div class="flex gap-1">
					{#if visit.prescription}
						<Button variant="ghost" size="sm" href="/print/prescription/{visit.id}">
							<Printer />{m.visits_print()}
						</Button>
					{/if}
					<Button variant="ghost" size="sm" href="/visits/{visit.id}"><Pencil />{m.common_edit()}</Button>
				</div>
			</div>

			<div class="space-y-3 px-4 py-3">
				<ul class="space-y-1.5 text-sm">
					{#each visit.acts as act, index (index)}
						{@const highlighted = !!tooth && touches(act.teeth, tooth)}
						<li class={cn('flex items-start gap-2', tooth && !highlighted && 'text-muted-foreground')}>
							{#if act.teeth}
								<Badge variant={highlighted ? 'default' : 'outline'} class="shrink-0 font-mono tabular-nums"
									>{formatTeeth(act.teeth)}</Badge
								>
							{:else}
								<span class="mt-2 size-1.5 shrink-0 rounded-full bg-muted-foreground/50" aria-hidden="true"></span>
							{/if}
							<span>{act.act}</span>
						</li>
					{/each}
				</ul>

				{#if visit.notes}
					<p class="rounded-md bg-muted/60 px-3 py-2 text-sm whitespace-pre-line text-muted-foreground">
						{visit.notes}
					</p>
				{/if}

				{#if visit.prescription}
					<details class="group rounded-md border bg-muted/30">
						<summary class="flex cursor-pointer list-none items-center gap-2 px-3 py-2 text-sm select-none">
							<Pill class="size-4 text-primary-strong" />
							<span class="font-medium">{m.visits_prescription_title()}</span>
							<span class="text-muted-foreground">
								· {m.visits_items_count({ count: visit.prescription.items.length })}
								{#if visit.prescription.printedAt}
									· {m.visits_printed_at({ date: formatDate(visit.prescription.printedAt) })}
								{/if}
							</span>
							<ChevronDown class="ms-auto size-4 text-muted-foreground transition-transform group-open:rotate-180" />
						</summary>
						<ol class="space-y-1 border-t px-3 py-2 text-sm">
							{#each visit.prescription.items as item, index (index)}
								<li>
									<span class="font-medium">{item.medicine}</span>
									{#if item.dosage || item.duration}
										<span class="text-muted-foreground"
											>— {[item.dosage, item.duration].filter(Boolean).join(', ')}</span
										>
									{/if}
								</li>
							{/each}
						</ol>
					</details>
				{/if}

				{#if visit.nextAppointment}
					<p class="flex items-center gap-1.5 text-xs text-muted-foreground">
						<CalendarClock class="size-3.5" />
						{m.visits_next_chip({ when: formatDateTime(visit.nextAppointment.startsAt) })}
					</p>
				{/if}
			</div>
		</li>
	{/each}
</ol>

{#if !showAll && !tooth && shown.length > RECENT}
	<Button variant="ghost" class="mt-3 w-full" onclick={() => (showAll = true)}>
		{m.visits_show_older({ count: shown.length - RECENT })}
	</Button>
{/if}
