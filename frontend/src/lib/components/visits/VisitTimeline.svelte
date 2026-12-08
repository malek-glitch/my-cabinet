<script lang="ts">
	import CalendarClock from '@lucide/svelte/icons/calendar-clock';
	import Pencil from '@lucide/svelte/icons/pencil';
	import Pill from '@lucide/svelte/icons/pill';
	import Printer from '@lucide/svelte/icons/printer';
	import { Badge } from '$lib/components/ui/badge';
	import { Button } from '$lib/components/ui/button';
	import { formatDate, formatDateTime, formatLocalDate } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import { formatTeeth } from './teeth';
	import type { Visit } from './visit-form.svelte';

	let { visits }: { visits: Visit[] } = $props();
</script>

<ol class="relative space-y-6 border-s ps-6">
	{#each visits as visit (visit.id)}
		<li class="relative">
			<span class="absolute -start-[1.95rem] top-1.5 size-3 rounded-full border-2 border-background bg-primary"></span>
			<div class="flex flex-wrap items-baseline justify-between gap-2">
				<h3 class="font-medium">{formatLocalDate(visit.date, { dateStyle: 'full' })}</h3>
				<div class="flex gap-1">
					{#if visit.prescription}
						<Button variant="ghost" size="sm" href="/print/prescription/{visit.id}">
							<Printer />{m.visits_print()}
						</Button>
					{/if}
					<Button variant="ghost" size="icon" href="/visits/{visit.id}" aria-label={m.visits_edit_title()}>
						<Pencil />
					</Button>
				</div>
			</div>
			<ul class="mt-2 space-y-1 text-sm">
				{#each visit.acts as act, index (index)}
					<li class="flex gap-2">
						{#if act.teeth}
							<Badge variant="outline" class="shrink-0 font-mono">{formatTeeth(act.teeth)}</Badge>
						{/if}
						<span>{act.act}</span>
					</li>
				{/each}
			</ul>
			{#if visit.notes}
				<p class="mt-2 text-sm whitespace-pre-line text-muted-foreground">{visit.notes}</p>
			{/if}
			{#if visit.prescription || visit.nextAppointment}
				<div class="mt-3 flex flex-wrap gap-2 text-xs">
					{#if visit.prescription}
						<span
							class="inline-flex items-center gap-1.5 rounded-md bg-muted px-2 py-1"
							title={visit.prescription.items.map((item) => item.medicine).join(', ')}
						>
							<Pill class="size-3.5" />
							{m.visits_items_count({ count: visit.prescription.items.length })}
							{#if visit.prescription.printedAt}
								· {m.visits_printed_at({ date: formatDate(visit.prescription.printedAt) })}
							{/if}
						</span>
					{/if}
					{#if visit.nextAppointment}
						<span class="inline-flex items-center gap-1.5 rounded-md bg-muted px-2 py-1">
							<CalendarClock class="size-3.5" />
							{m.visits_next_chip({ when: formatDateTime(visit.nextAppointment.startsAt) })}
						</span>
					{/if}
				</div>
			{/if}
		</li>
	{/each}
</ol>
