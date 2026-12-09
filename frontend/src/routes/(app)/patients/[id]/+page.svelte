<script lang="ts">
	import Archive from '@lucide/svelte/icons/archive';
	import ArchiveRestore from '@lucide/svelte/icons/archive-restore';
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import Cake from '@lucide/svelte/icons/cake';
	import CalendarClock from '@lucide/svelte/icons/calendar-clock';
	import CalendarPlus from '@lucide/svelte/icons/calendar-plus';
	import ClipboardPlus from '@lucide/svelte/icons/clipboard-plus';
	import Ellipsis from '@lucide/svelte/icons/ellipsis';
	import Pencil from '@lucide/svelte/icons/pencil';
	import Phone from '@lucide/svelte/icons/phone';
	import Pill from '@lucide/svelte/icons/pill';
	import Printer from '@lucide/svelte/icons/printer';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import X from '@lucide/svelte/icons/x';
	import { goto, invalidate } from '$app/navigation';
	import { idleLock } from '$lib/auth/idle-lock.svelte';
	import { api, call } from '$lib/api/client';
	import { ApiError, errorMessage } from '$lib/api/errors';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { timePart } from '$lib/components/agenda/agenda';
	import AppointmentDialog from '$lib/components/agenda/AppointmentDialog.svelte';
	import PatientFields from '$lib/components/patients/PatientFields.svelte';
	import TeethChart from '$lib/components/patients/TeethChart.svelte';
	import { toothCounts } from '$lib/components/visits/tooth-counts';
	import VisitTimeline from '$lib/components/visits/VisitTimeline.svelte';
	import { formFromPatient, fullName, patientSchema, toRequest } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import * as Dialog from '$lib/components/ui/dialog';
	import * as DropdownMenu from '$lib/components/ui/dropdown-menu';
	import * as Empty from '$lib/components/ui/empty';
	import { createForm } from '$lib/forms/form.svelte';
	import { ageInYears, formatDate, formatLocalDate, formatRelativeDay } from '$lib/i18n/format';
	import { isTypingTarget } from '$lib/shortcuts';
	import { afterMenuClose } from '$lib/utils';
	import { toast } from 'svelte-sonner';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();
	const patient = $derived(data.patient);

	let editing = $state(false);
	let booking = $state(false);
	let bookingKey = $state(0);
	let confirmingArchive = $state(false);
	let stale = $state(false);

	const form = createForm({
		schema: patientSchema,
		initial: () => formFromPatient(data.patient),
		onSubmit: async (values) => {
			try {
				// `version` is what this edit started from: the API refuses to overwrite a newer one (409).
				await call(
					api.PUT('/api/v1/patients/{id}', {
						params: { path: { id: patient.id } },
						body: { ...toRequest(values), version: patient.version },
					}),
				);
			} catch (error) {
				if (error instanceof ApiError && error.code === 'conflict.stale') stale = true;
				throw error;
			}
			toast.success(m.patients_saved());
			editing = false;
			await invalidate('app:patient');
		},
	});

	function startEditing() {
		form.reset();
		stale = false;
		editing = true;
	}

	async function reloadAfterConflict() {
		await invalidate('app:patient');
		form.reset();
		stale = false;
	}

	async function setArchived(archived: boolean) {
		try {
			await call(
				api.PUT('/api/v1/patients/{id}/archived', { params: { path: { id: patient.id } }, body: { archived } }),
			);
		} catch (error) {
			toast.error(errorMessage(error));
			throw error;
		}
		toast.success(archived ? m.patients_archived_toast() : m.patients_restored_toast());
		await Promise.all([invalidate('app:patient'), invalidate('app:patients')]);
	}

	function book() {
		bookingKey += 1;
		booking = true;
	}

	// --- At a glance
	const lastVisit = $derived(data.visits[0] ?? null);
	const nextAppointment = $derived(data.upcoming[0] ?? null);
	const lastPrescription = $derived(data.visits.find((visit) => visit.prescription) ?? null);
	const initials = $derived(`${patient.lastName.charAt(0)}${patient.firstName.charAt(0)}`.toUpperCase());

	const counts = $derived(toothCounts(data.visits));
	let selectedTooth = $state<string | null>(null);

	/** S new session, R book an appointment, E edit the file (outside fields and dialogs). */
	function onKeydown(event: KeyboardEvent) {
		if (event.ctrlKey || event.metaKey || event.altKey || isTypingTarget(event.target) || idleLock.locked) return;
		if (document.querySelector('[role="dialog"], [role="alertdialog"], [role="menu"]') || patient.archived) return;
		const key = event.key.toLowerCase();
		if (key === 's') void goto(`/patients/${patient.id}/visits/new`);
		else if (key === 'r') book();
		else if (key === 'e') startEditing();
		else return;
		event.preventDefault();
	}
</script>

<svelte:window onkeydown={onKeydown} />

<Seo title={fullName(patient)} />

<div class="mb-3">
	<Button variant="ghost" size="sm" href="/patients" class="-ms-2">
		<ArrowLeft class="rtl:rotate-180" />{m.patients_back()}
	</Button>
</div>

{#if patient.archived}
	<div class="mb-4 flex flex-wrap items-center justify-between gap-2 rounded-lg border bg-muted px-4 py-2.5 text-sm">
		<span class="flex items-center gap-2"><Archive class="size-4" />{m.patients_archived_banner()}</span>
		<Button size="sm" variant="outline" onclick={() => setArchived(false)}
			><ArchiveRestore />{m.patients_restore()}</Button
		>
	</div>
{/if}

<!-- Who: identity and the main actions. -->
<header class="flex flex-wrap items-start gap-4">
	<div
		class="grid size-14 shrink-0 place-items-center rounded-full bg-primary/15 text-lg font-semibold text-primary-strong"
		aria-hidden="true"
	>
		{initials}
	</div>
	<div class="min-w-0 flex-1 space-y-1.5">
		<h1 class="text-2xl font-semibold tracking-tight">{fullName(patient)}</h1>
		<div class="flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-muted-foreground">
			<span class="inline-flex items-center gap-1.5">
				<Cake class="size-4" />
				{#if patient.birthDate}
					<span class="text-foreground">{m.patients_age({ count: ageInYears(patient.birthDate) })}</span>
					· {formatLocalDate(patient.birthDate, { dateStyle: 'long' })}
				{:else}
					{m.patients_no_birth_date()}
				{/if}
			</span>
			{#if patient.phone}
				<a
					href="tel:{patient.phone.replace(/[^0-9+]/g, '')}"
					class="inline-flex items-center gap-1.5 text-foreground hover:text-primary-strong hover:underline"
				>
					<Phone class="size-4" /><span dir="ltr" class="tabular-nums">{patient.phone}</span>
				</a>
			{:else}
				<button type="button" class="inline-flex items-center gap-1.5 hover:text-foreground" onclick={startEditing}>
					<Phone class="size-4" />{m.patients_add_phone()}
				</button>
			{/if}
		</div>
	</div>
	{#if !patient.archived}
		<div class="flex w-full flex-wrap items-center gap-2 sm:w-auto">
			<Button variant="outline" onclick={book} title={m.patients_shortcut({ key: 'R' })}>
				<CalendarPlus />{m.patients_book()}
			</Button>
			<Button href="/patients/{patient.id}/visits/new" title={m.patients_shortcut({ key: 'S' })}>
				<ClipboardPlus />{m.visits_new()}
			</Button>
			<DropdownMenu.Root>
				<DropdownMenu.Trigger>
					{#snippet child({ props })}
						<Button variant="ghost" size="icon" aria-label={m.common_actions()} {...props}><Ellipsis /></Button>
					{/snippet}
				</DropdownMenu.Trigger>
				<!-- No focus return on close: it would dismiss a dialog opened from an item. -->
				<DropdownMenu.Content align="end" onCloseAutoFocus={(event) => event.preventDefault()}>
					<DropdownMenu.Item onSelect={() => afterMenuClose(startEditing)}
						><Pencil />{m.patients_edit_title()}</DropdownMenu.Item
					>
					<DropdownMenu.Separator />
					<DropdownMenu.Item onSelect={() => afterMenuClose(() => (confirmingArchive = true))}>
						<Archive />{m.patients_archive()}
					</DropdownMenu.Item>
				</DropdownMenu.Content>
			</DropdownMenu.Root>
		</div>
	{/if}
</header>

<!-- What to know before treating: always right under the name. -->
{#if patient.observations}
	<div
		class="mt-5 flex items-start gap-3 rounded-lg border border-amber-500/50 bg-amber-50 px-4 py-3 dark:border-amber-400/40 dark:bg-amber-950/30"
		role="note"
		aria-label={m.patients_obs_title()}
	>
		<TriangleAlert class="mt-0.5 size-5 shrink-0 text-amber-600 dark:text-amber-400" />
		<div class="min-w-0 flex-1">
			<p class="text-sm font-semibold text-amber-900 dark:text-amber-200">{m.patients_obs_title()}</p>
			<p class="text-sm whitespace-pre-line">{patient.observations}</p>
		</div>
		{#if !patient.archived}
			<Button variant="ghost" size="sm" onclick={startEditing}>{m.common_edit()}</Button>
		{/if}
	</div>
{:else}
	<div class="mt-5 flex items-center justify-between gap-2 rounded-lg border border-dashed px-4 py-2.5 text-sm">
		<span class="text-muted-foreground">{m.patients_obs_none()}</span>
		{#if !patient.archived}
			<Button variant="ghost" size="sm" onclick={startEditing}>{m.patients_obs_add()}</Button>
		{/if}
	</div>
{/if}

<!-- At a glance. -->
<dl class="mt-4 grid gap-3 sm:grid-cols-3">
	<div class="rounded-lg border bg-card px-4 py-3">
		<dt class="text-xs text-muted-foreground">{m.patients_stat_visits()}</dt>
		<dd class="text-xl font-semibold tabular-nums">{data.visits.length}</dd>
	</div>
	<div class="rounded-lg border bg-card px-4 py-3">
		<dt class="text-xs text-muted-foreground">{m.patients_stat_last()}</dt>
		<dd class="font-semibold first-letter:uppercase">
			{#if lastVisit}
				{formatRelativeDay(lastVisit.date)}
				<span class="block text-xs font-normal text-muted-foreground">{formatLocalDate(lastVisit.date)}</span>
			{:else}
				<span class="text-muted-foreground">—</span>
			{/if}
		</dd>
	</div>
	<div class="rounded-lg border bg-card px-4 py-3">
		<dt class="text-xs text-muted-foreground">{m.patients_stat_next()}</dt>
		<dd class="font-semibold">
			{#if nextAppointment}
				<a href="/agenda?date={nextAppointment.startsAt.slice(0, 10)}" class="hover:underline">
					<span class="first-letter:uppercase">{formatRelativeDay(nextAppointment.startsAt.slice(0, 10))}</span>
					<span class="block text-xs font-normal text-muted-foreground first-letter:uppercase">
						{formatLocalDate(nextAppointment.startsAt.slice(0, 10), { weekday: 'long', day: 'numeric', month: 'long' })}
						· {timePart(nextAppointment.startsAt)}
					</span>
				</a>
			{:else if !patient.archived}
				<button type="button" class="text-sm font-normal text-primary-strong hover:underline" onclick={book}>
					{m.patients_book()}
				</button>
			{:else}
				<span class="text-muted-foreground">—</span>
			{/if}
		</dd>
	</div>
</dl>

<div class="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
	<!-- History -->
	<section aria-labelledby="history-title">
		<div class="mb-3 flex flex-wrap items-center justify-between gap-2">
			<h2 id="history-title" class="text-lg font-semibold">{m.patients_visits_title()}</h2>
			{#if selectedTooth}
				<Button variant="secondary" size="sm" onclick={() => (selectedTooth = null)}>
					{m.patients_filter_tooth({ tooth: selectedTooth })}<X />
				</Button>
			{/if}
		</div>
		{#if data.visits.length}
			<VisitTimeline visits={data.visits} tooth={selectedTooth} />
		{:else}
			<Empty.Root class="border border-dashed">
				<Empty.Header>
					<Empty.Media variant="icon"><CalendarClock /></Empty.Media>
					<Empty.Title>{m.patients_visits_empty()}</Empty.Title>
				</Empty.Header>
				{#if !patient.archived}
					<Empty.Content>
						<Button href="/patients/{patient.id}/visits/new"><ClipboardPlus />{m.patients_first_visit()}</Button>
					</Empty.Content>
				{/if}
			</Empty.Root>
		{/if}
	</section>

	<aside class="space-y-4">
		<Card.Root class="gap-3">
			<Card.Header>
				<Card.Title class="text-base">{m.patients_upcoming_title()}</Card.Title>
			</Card.Header>
			<Card.Content>
				{#if data.upcoming.length}
					<ul class="space-y-1 text-sm">
						{#each data.upcoming as appointment (appointment.id)}
							<li>
								<a
									href="/agenda?date={appointment.startsAt.slice(0, 10)}"
									class="-mx-2 flex items-baseline justify-between gap-2 rounded-md px-2 py-1.5 hover:bg-muted"
								>
									<span>
										<span class="font-medium first-letter:uppercase"
											>{formatLocalDate(appointment.startsAt.slice(0, 10), {
												weekday: 'short',
												day: 'numeric',
												month: 'short',
											})}</span
										>
										{#if appointment.reason}<span class="block text-muted-foreground">{appointment.reason}</span>{/if}
									</span>
									<span class="tabular-nums">{timePart(appointment.startsAt)}</span>
								</a>
							</li>
						{/each}
					</ul>
				{:else}
					<p class="text-sm text-muted-foreground">{m.patients_no_upcoming()}</p>
				{/if}
			</Card.Content>
		</Card.Root>

		<!-- Only for sessions recorded when the editor still asked for teeth. -->
		{#if counts.size}
			<Card.Root class="gap-3">
				<Card.Header>
					<Card.Title class="text-base">{m.patients_teeth_title()}</Card.Title>
					<Card.Description>{m.patients_teeth_hint()}</Card.Description>
				</Card.Header>
				<Card.Content>
					<TeethChart {counts} bind:selected={selectedTooth} />
				</Card.Content>
			</Card.Root>
		{/if}

		{#if lastPrescription?.prescription}
			<Card.Root class="gap-3">
				<Card.Header>
					<Card.Title class="flex items-center gap-2 text-base"
						><Pill class="size-4" />{m.patients_last_prescription()}</Card.Title
					>
					<Card.Description>{formatLocalDate(lastPrescription.date, { dateStyle: 'long' })}</Card.Description>
				</Card.Header>
				<Card.Content class="space-y-3">
					<ol class="space-y-1 text-sm">
						{#each lastPrescription.prescription.items as item, index (index)}
							<li>
								<span class="font-medium">{item.medicine}</span>
								{#if item.dosage || item.duration}
									<span class="block text-xs text-muted-foreground"
										>{[item.dosage, item.duration].filter(Boolean).join(' — ')}</span
									>
								{/if}
							</li>
						{/each}
					</ol>
					<Button variant="outline" size="sm" class="w-full" href="/print/prescription/{lastPrescription.id}">
						<Printer />{m.patients_reprint()}
					</Button>
				</Card.Content>
			</Card.Root>
		{/if}

		<p class="px-1 text-xs text-muted-foreground">
			{m.patients_since({ date: formatDate(patient.createdAt) })}
			{#if !patient.archived}· {m.patients_keys_hint()}{/if}
		</p>
	</aside>
</div>

<Dialog.Root bind:open={editing}>
	<Dialog.Content class="sm:max-w-2xl">
		<Dialog.Header>
			<Dialog.Title>{m.patients_edit_title()}</Dialog.Title>
		</Dialog.Header>
		<form onsubmit={form.submit} novalidate class="space-y-6">
			<FormAlert message={form.formError} />
			{#if stale}
				<Button type="button" variant="outline" size="sm" onclick={reloadAfterConflict}>{m.common_reload()}</Button>
			{/if}
			<PatientFields {form} idPrefix="edit-patient" />
			<Dialog.Footer>
				<Button type="button" variant="outline" onclick={() => (editing = false)}>{m.common_cancel()}</Button>
				<SubmitButton busy={form.submitting} disabled={stale}>{m.common_save()}</SubmitButton>
			</Dialog.Footer>
		</form>
	</Dialog.Content>
</Dialog.Root>

<ConfirmDialog
	bind:open={confirmingArchive}
	title={m.patients_archive_title()}
	description={m.patients_archive_body()}
	confirmLabel={m.patients_archive()}
	destructive={false}
	onConfirm={() => setArchived(true)}
/>

{#key bookingKey}
	<AppointmentDialog
		bind:open={booking}
		patient={{ ...patient, hasObservations: !!patient.observations }}
		onsaved={async () => {
			toast.success(m.agenda_saved());
			await invalidate('app:patient');
		}}
	/>
{/key}
