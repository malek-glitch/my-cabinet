<script lang="ts">
	import CalendarX from '@lucide/svelte/icons/calendar-x';
	import ChevronLeft from '@lucide/svelte/icons/chevron-left';
	import ChevronRight from '@lucide/svelte/icons/chevron-right';
	import Ellipsis from '@lucide/svelte/icons/ellipsis';
	import Phone from '@lucide/svelte/icons/phone';
	import Play from '@lucide/svelte/icons/play';
	import Plus from '@lucide/svelte/icons/plus';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import { goto, invalidate } from '$app/navigation';
	import { page } from '$app/state';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import {
		addDays,
		endTime,
		timePart,
		datePart,
		type AgendaEntry,
		type AppointmentStatus,
	} from '$lib/components/agenda/agenda';
	import AppointmentDialog from '$lib/components/agenda/AppointmentDialog.svelte';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import { fullName } from '$lib/components/patients/schema';
	import { Badge } from '$lib/components/ui/badge';
	import { Button } from '$lib/components/ui/button';
	import * as DropdownMenu from '$lib/components/ui/dropdown-menu';
	import * as Empty from '$lib/components/ui/empty';
	import { Input } from '$lib/components/ui/input';
	import { formatLocalDate, toIsoDate } from '$lib/i18n/format';
	import { withQuery } from '$lib/navigation';
	import { m } from '$lib/paraglide/messages';
	import { isTypingTarget } from '$lib/shortcuts';
	import { afterMenuClose, cn } from '$lib/utils';

	let { data } = $props();

	const today = toIsoDate(new Date());
	const step = $derived(data.view === 'week' ? 7 : 1);
	const go = (changes: Record<string, string | null>) =>
		goto(withQuery(page.url, changes), { keepFocus: true, noScroll: true });

	const title = $derived(
		data.view === 'week'
			? m.agenda_week_of({ date: formatLocalDate(data.days[0], { day: 'numeric', month: 'long' }) })
			: formatLocalDate(data.date, { dateStyle: 'full' }),
	);

	const STATUS: Record<AppointmentStatus, { label: () => string; class: string }> = {
		PLANNED: { label: m.agenda_status_planned, class: '' },
		DONE: {
			label: m.agenda_status_done,
			class: 'bg-emerald-100 text-emerald-900 dark:bg-emerald-950 dark:text-emerald-200',
		},
		CANCELLED: { label: m.agenda_status_cancelled, class: 'bg-muted text-muted-foreground line-through' },
		MISSED: {
			label: m.agenda_status_missed,
			class: 'bg-amber-100 text-amber-900 dark:bg-amber-950 dark:text-amber-200',
		},
	};

	const byDay = $derived(
		Object.groupBy(data.entries, (entry: AgendaEntry) => datePart(entry.appointment.startsAt)) as Record<
			string,
			AgendaEntry[]
		>,
	);
	const planned = $derived(data.entries.filter((entry) => entry.appointment.status === 'PLANNED').length);

	// --- Dialogs: one appointment form at a time, restarted by `dialogKey`.
	let dialogOpen = $state(false);
	let dialogEntry = $state<AgendaEntry | null>(null);
	let dialogKey = $state(0);
	function openDialog(entry: AgendaEntry | null = null) {
		dialogEntry = entry;
		dialogKey += 1;
		dialogOpen = true;
	}

	async function saved(entry: AgendaEntry) {
		toast.success(m.agenda_saved());
		const day = datePart(entry.appointment.startsAt);
		if (data.view === 'day' && day !== data.date) await go({ date: day });
		else await invalidate('app:agenda');
	}

	async function setStatus(entry: AgendaEntry, status: AppointmentStatus) {
		try {
			await call(
				api.PUT('/api/v1/appointments/{id}/status', {
					params: { path: { id: entry.appointment.id } },
					body: { status },
				}),
			);
			await invalidate('app:agenda');
		} catch (error) {
			toast.error(errorMessage(error));
		}
	}

	let deleting = $state<AgendaEntry | null>(null);
	let confirmingDelete = $state(false);
	async function remove() {
		if (!deleting) return;
		try {
			await call(api.DELETE('/api/v1/appointments/{id}', { params: { path: { id: deleting.appointment.id } } }));
		} catch (error) {
			toast.error(errorMessage(error));
			throw error;
		}
		toast.success(m.agenda_deleted());
		await invalidate('app:agenda');
	}

	/** ← → change day (or week), T comes back to today, outside of fields and dialogs. */
	function onKeydown(event: KeyboardEvent) {
		if (event.ctrlKey || event.metaKey || event.altKey || isTypingTarget(event.target)) return;
		if (document.querySelector('[role="dialog"], [role="alertdialog"], [role="menu"]')) return;
		if (event.key === 'ArrowLeft') void go({ date: addDays(data.date, -step) });
		else if (event.key === 'ArrowRight') void go({ date: addDays(data.date, step) });
		else if (event.key === 't' || event.key === 'T') void go({ date: null });
	}
</script>

<svelte:window onkeydown={onKeydown} />

<Seo title={m.nav_agenda()} />

{#snippet entryActions(entry: AgendaEntry)}
	<DropdownMenu.Root>
		<DropdownMenu.Trigger>
			{#snippet child({ props })}
				<Button variant="ghost" size="icon" aria-label={m.common_actions()} {...props}><Ellipsis /></Button>
			{/snippet}
		</DropdownMenu.Trigger>
		<!-- No focus return on close: it would dismiss a dialog opened from an item. -->
		<DropdownMenu.Content align="end" onCloseAutoFocus={(event) => event.preventDefault()}>
			<DropdownMenu.Item onSelect={() => goto(`/patients/${entry.patient.id}`)}
				>{m.agenda_open_file()}</DropdownMenu.Item
			>
			{#if entry.appointment.status !== 'DONE'}
				<DropdownMenu.Item onSelect={() => afterMenuClose(() => openDialog(entry))}
					>{m.agenda_reschedule()}</DropdownMenu.Item
				>
				{#if entry.appointment.status === 'PLANNED'}
					<DropdownMenu.Item onSelect={() => setStatus(entry, 'MISSED')}>{m.agenda_mark_missed()}</DropdownMenu.Item>
					<DropdownMenu.Item onSelect={() => setStatus(entry, 'CANCELLED')}
						>{m.agenda_mark_cancelled()}</DropdownMenu.Item
					>
				{:else}
					<DropdownMenu.Item onSelect={() => setStatus(entry, 'PLANNED')}>{m.agenda_mark_planned()}</DropdownMenu.Item>
				{/if}
				<DropdownMenu.Separator />
				<DropdownMenu.Item
					variant="destructive"
					onSelect={() =>
						afterMenuClose(() => {
							deleting = entry;
							confirmingDelete = true;
						})}>{m.common_delete()}</DropdownMenu.Item
				>
			{/if}
		</DropdownMenu.Content>
	</DropdownMenu.Root>
{/snippet}

<div class="mb-6 flex flex-wrap items-center justify-between gap-3">
	<div class="flex items-center gap-2">
		<Button
			variant="outline"
			size="icon"
			aria-label={m.agenda_previous()}
			onclick={() => go({ date: addDays(data.date, -step) })}
		>
			<ChevronLeft class="rtl:rotate-180" />
		</Button>
		<Button
			variant="outline"
			size="icon"
			aria-label={m.agenda_next()}
			onclick={() => go({ date: addDays(data.date, step) })}
		>
			<ChevronRight class="rtl:rotate-180" />
		</Button>
		<Button variant="ghost" disabled={data.date === today} onclick={() => go({ date: null })}>{m.agenda_today()}</Button
		>
		<h1 class="ms-2 text-xl font-semibold tracking-tight first-letter:uppercase">{title}</h1>
	</div>
	<div class="flex flex-wrap items-center gap-2">
		<Input
			type="date"
			class="w-40"
			aria-label={m.agenda_go_to_date()}
			value={data.date}
			onchange={(event) => event.currentTarget.value && go({ date: event.currentTarget.value })}
		/>
		<div class="flex rounded-md border p-0.5" role="group" aria-label={m.agenda_view()}>
			<Button
				size="sm"
				variant={data.view === 'day' ? 'secondary' : 'ghost'}
				aria-pressed={data.view === 'day'}
				onclick={() => go({ view: null })}
			>
				{m.agenda_view_day()}
			</Button>
			<Button
				size="sm"
				variant={data.view === 'week' ? 'secondary' : 'ghost'}
				aria-pressed={data.view === 'week'}
				onclick={() => go({ view: 'week' })}
			>
				{m.agenda_view_week()}
			</Button>
		</div>
		<Button onclick={() => openDialog()}><Plus />{m.agenda_new()}</Button>
	</div>
</div>

{#if data.view === 'day'}
	{#if data.entries.length === 0}
		<Empty.Root class="border border-dashed">
			<Empty.Header>
				<Empty.Media variant="icon"><CalendarX /></Empty.Media>
				<Empty.Title>{m.agenda_empty()}</Empty.Title>
			</Empty.Header>
			<Empty.Content>
				<Button variant="outline" onclick={() => openDialog()}><Plus />{m.agenda_new()}</Button>
			</Empty.Content>
		</Empty.Root>
	{:else}
		<p class="mb-3 text-sm text-muted-foreground">{m.agenda_day_summary({ count: planned })}</p>
		<ol class="divide-y overflow-hidden rounded-xl border bg-card">
			{#each data.entries as entry (entry.appointment.id)}
				{@const appointment = entry.appointment}
				{@const done = appointment.status === 'DONE'}
				<li
					class={cn(
						'flex flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3',
						appointment.status !== 'PLANNED' && !done && 'opacity-60',
					)}
				>
					<div class="w-24 shrink-0 tabular-nums">
						<p class="font-semibold">{timePart(appointment.startsAt)}</p>
						<p class="text-xs text-muted-foreground">{endTime(appointment.startsAt, appointment.durationMin)}</p>
					</div>
					<div class="min-w-0 flex-1">
						<a href="/patients/{entry.patient.id}" class="flex items-center gap-2 font-medium hover:underline">
							<span class="truncate">{fullName(entry.patient)}</span>
							{#if entry.patient.hasObservations}
								<TriangleAlert
									class="size-4 shrink-0 text-amber-600 dark:text-amber-400"
									aria-label={m.patients_observations_flag()}
								/>
							{/if}
						</a>
						<p class="flex flex-wrap items-center gap-x-3 text-sm text-muted-foreground">
							{#if appointment.reason}<span>{appointment.reason}</span>{/if}
							{#if entry.patient.phone}
								<span class="inline-flex items-center gap-1"
									><Phone class="size-3" /><span dir="ltr">{entry.patient.phone}</span></span
								>
							{/if}
						</p>
					</div>
					{#if appointment.status !== 'PLANNED'}
						<Badge variant="secondary" class={STATUS[appointment.status].class}
							>{STATUS[appointment.status].label()}</Badge
						>
					{/if}
					<div class="flex items-center gap-1">
						{#if appointment.status === 'PLANNED'}
							<Button size="sm" href="/patients/{entry.patient.id}/visits/new?appointment={appointment.id}">
								<Play />{m.agenda_start_session()}
							</Button>
						{:else if done && appointment.visitId}
							<Button size="sm" variant="ghost" href="/visits/{appointment.visitId}">{m.agenda_view_session()}</Button>
						{/if}
						{@render entryActions(entry)}
					</div>
				</li>
			{/each}
		</ol>
	{/if}
{:else}
	<div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
		{#each data.days as day (day)}
			{@const entries = byDay[day] ?? []}
			<section class={cn('min-h-32 rounded-xl border bg-card p-2', day === today && 'border-primary/60')}>
				<a
					href={withQuery(page.url, { date: day, view: null })}
					class="mb-2 flex items-baseline justify-between rounded-md px-1 hover:bg-muted"
				>
					<span class="text-sm font-medium first-letter:uppercase">{formatLocalDate(day, { weekday: 'short' })}</span>
					<span
						class={cn(
							'text-sm tabular-nums',
							day === today ? 'font-semibold text-primary-strong' : 'text-muted-foreground',
						)}
					>
						{formatLocalDate(day, { day: 'numeric', month: 'short' })}
					</span>
				</a>
				<ul class="space-y-1">
					{#each entries as entry (entry.appointment.id)}
						<li>
							<button
								type="button"
								class={cn(
									'w-full rounded-md bg-muted/60 px-2 py-1 text-start text-xs hover:bg-muted',
									entry.appointment.status !== 'PLANNED' && STATUS[entry.appointment.status].class,
								)}
								onclick={() =>
									entry.appointment.status === 'DONE' ? goto(`/patients/${entry.patient.id}`) : openDialog(entry)}
							>
								<span class="font-semibold tabular-nums">{timePart(entry.appointment.startsAt)}</span>
								<span class="block truncate">{fullName(entry.patient)}</span>
							</button>
						</li>
					{/each}
				</ul>
			</section>
		{/each}
	</div>
{/if}

<p class="mt-6 hidden text-xs text-muted-foreground sm:block">{m.agenda_keys_hint()}</p>

{#key dialogKey}
	<AppointmentDialog bind:open={dialogOpen} entry={dialogEntry} date={data.date} onsaved={saved} />
{/key}

<ConfirmDialog
	bind:open={confirmingDelete}
	title={m.agenda_delete_title()}
	description={m.agenda_delete_body()}
	confirmLabel={m.common_delete()}
	onConfirm={remove}
/>
