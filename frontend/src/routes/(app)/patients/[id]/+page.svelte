<script lang="ts">
	import Archive from '@lucide/svelte/icons/archive';
	import ArchiveRestore from '@lucide/svelte/icons/archive-restore';
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import CalendarClock from '@lucide/svelte/icons/calendar-clock';
	import CalendarPlus from '@lucide/svelte/icons/calendar-plus';
	import Plus from '@lucide/svelte/icons/plus';
	import Pencil from '@lucide/svelte/icons/pencil';
	import Phone from '@lucide/svelte/icons/phone';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import { invalidate } from '$app/navigation';
	import { api, call } from '$lib/api/client';
	import { ApiError, errorMessage } from '$lib/api/errors';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { timePart } from '$lib/components/agenda/agenda';
	import AppointmentDialog from '$lib/components/agenda/AppointmentDialog.svelte';
	import PatientFields from '$lib/components/patients/PatientFields.svelte';
	import VisitTimeline from '$lib/components/visits/VisitTimeline.svelte';
	import { formFromPatient, fullName, patientSchema, toRequest } from '$lib/components/patients/schema';
	import { Badge } from '$lib/components/ui/badge';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import * as Dialog from '$lib/components/ui/dialog';
	import * as Empty from '$lib/components/ui/empty';
	import { createForm } from '$lib/forms/form.svelte';
	import { ageInYears, formatDate, formatLocalDate } from '$lib/i18n/format';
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
</script>

<Seo title={fullName(patient)} />

<div class="mb-4">
	<Button variant="ghost" size="sm" href="/patients" class="-ms-2">
		<ArrowLeft class="rtl:rotate-180" />{m.patients_back()}
	</Button>
</div>

<div class="grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
	<div class="space-y-4">
		<Card.Root>
			<Card.Header>
				<Card.Title class="flex flex-wrap items-center gap-2 text-2xl">
					<h1>{fullName(patient)}</h1>
					{#if patient.archived}<Badge variant="secondary">{m.patients_archived_badge()}</Badge>{/if}
				</Card.Title>
				<Card.Description class="flex flex-wrap items-center gap-x-4 gap-y-1">
					<span>
						{#if patient.birthDate}
							{m.patients_age({ count: ageInYears(patient.birthDate) })} · {formatLocalDate(patient.birthDate, {
								dateStyle: 'long',
							})}
						{:else}
							{m.patients_no_birth_date()}
						{/if}
					</span>
					{#if patient.phone}
						<a href="tel:{patient.phone.replace(/[^0-9+]/g, '')}" class="flex items-center gap-1.5 hover:underline">
							<Phone class="size-3.5" /><span dir="ltr">{patient.phone}</span>
						</a>
					{:else}
						<span>{m.patients_no_phone()}</span>
					{/if}
				</Card.Description>
				<Card.Action class="flex gap-1">
					<Button variant="ghost" size="sm" onclick={startEditing}><Pencil />{m.patients_edit()}</Button>
					{#if patient.archived}
						<Button variant="ghost" size="sm" onclick={() => setArchived(false)}>
							<ArchiveRestore />{m.patients_restore()}
						</Button>
					{:else}
						<Button
							variant="ghost"
							size="icon"
							aria-label={m.patients_archive()}
							title={m.patients_archive()}
							onclick={() => (confirmingArchive = true)}
						>
							<Archive />
						</Button>
					{/if}
				</Card.Action>
			</Card.Header>
		</Card.Root>

		<Card.Root>
			<Card.Header>
				<Card.Title>{m.patients_visits_title()}</Card.Title>
				{#if !patient.archived}
					<Card.Action>
						<Button href="/patients/{patient.id}/visits/new"><Plus />{m.visits_new()}</Button>
					</Card.Action>
				{/if}
			</Card.Header>
			<Card.Content>
				{#if data.visits.length}
					<VisitTimeline visits={data.visits} />
				{:else}
					<Empty.Root class="border border-dashed">
						<Empty.Header>
							<Empty.Media variant="icon"><CalendarClock /></Empty.Media>
							<Empty.Description>{m.patients_visits_empty()}</Empty.Description>
						</Empty.Header>
					</Empty.Root>
				{/if}
			</Card.Content>
		</Card.Root>
	</div>

	<aside class="space-y-4">
		<Card.Root
			class={patient.observations
				? 'border-amber-500/50 bg-amber-50 dark:border-amber-400/40 dark:bg-amber-950/30'
				: undefined}
		>
			<Card.Header>
				<Card.Title class="flex items-center gap-2 text-base">
					{#if patient.observations}<TriangleAlert class="size-4 text-amber-600 dark:text-amber-400" />{/if}
					{m.patients_observations_title()}
				</Card.Title>
			</Card.Header>
			<Card.Content>
				{#if patient.observations}
					<p class="text-sm whitespace-pre-line">{patient.observations}</p>
				{:else}
					<p class="text-sm text-muted-foreground">{m.patients_no_observations()}</p>
				{/if}
			</Card.Content>
		</Card.Root>
		<Card.Root>
			<Card.Header>
				<Card.Title class="text-base">{m.patients_upcoming_title()}</Card.Title>
				{#if !patient.archived}
					<Card.Action>
						<Button
							variant="ghost"
							size="sm"
							onclick={() => {
								bookingKey += 1;
								booking = true;
							}}><CalendarPlus />{m.patients_book()}</Button
						>
					</Card.Action>
				{/if}
			</Card.Header>
			<Card.Content>
				{#if data.upcoming.length}
					<ul class="space-y-2 text-sm">
						{#each data.upcoming as appointment (appointment.id)}
							<li>
								<a
									href="/agenda?date={appointment.startsAt.slice(0, 10)}"
									class="-mx-2 block rounded-md px-2 py-1 hover:bg-muted"
								>
									<span class="font-medium first-letter:uppercase"
										>{formatLocalDate(appointment.startsAt.slice(0, 10), {
											weekday: 'short',
											day: 'numeric',
											month: 'short',
										})}</span
									>
									<span class="tabular-nums">· {timePart(appointment.startsAt)}</span>
									{#if appointment.reason}<span class="block text-muted-foreground">{appointment.reason}</span>{/if}
								</a>
							</li>
						{/each}
					</ul>
				{:else}
					<p class="text-sm text-muted-foreground">{m.patients_no_upcoming()}</p>
				{/if}
			</Card.Content>
		</Card.Root>
		<p class="px-1 text-xs text-muted-foreground">{m.patients_since({ date: formatDate(patient.createdAt) })}</p>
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
