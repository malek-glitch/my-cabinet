<script lang="ts">
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { fullName, type PatientSummary } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Dialog from '$lib/components/ui/dialog';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { m } from '$lib/paraglide/messages';
	import { datePart, timePart, type AgendaEntry } from './agenda';
	import PatientPicker from './PatientPicker.svelte';

	/**
	 * Books or reschedules an appointment. Render inside {#key}: the form starts from the props.
	 * `entry` = edit; otherwise new, optionally for `patient` on `date`.
	 */
	let {
		open = $bindable(false),
		entry = null,
		patient = null,
		date = '',
		onsaved,
	}: {
		open?: boolean;
		entry?: AgendaEntry | null;
		patient?: PatientSummary | null;
		date?: string;
		onsaved: (entry: AgendaEntry) => Promise<void> | void;
	} = $props();

	const DURATIONS = [15, 30, 45, 60, 90];

	// svelte-ignore state_referenced_locally
	let selected = $state<PatientSummary | null>(entry?.patient ?? patient);

	const schema = z.object({
		date: z.string().min(1, { error: () => m.validation_required() }),
		time: z.string().min(1, { error: () => m.validation_required() }),
		durationMin: z.number(),
		reason: z
			.string()
			.trim()
			.max(200, { error: () => m.validation_too_long() }),
	});

	// svelte-ignore state_referenced_locally
	const initial = entry
		? {
				date: datePart(entry.appointment.startsAt),
				time: timePart(entry.appointment.startsAt),
				durationMin: entry.appointment.durationMin,
				reason: entry.appointment.reason,
			}
		: { date, time: '09:00', durationMin: 30, reason: '' };

	let patientError = $state(false);

	const form = createForm({
		schema,
		initial,
		onSubmit: async (values) => {
			const startsAt = `${values.date}T${values.time}`;
			const body = { startsAt, durationMin: values.durationMin, reason: values.reason };
			const saved = entry
				? await call(
						api.PUT('/api/v1/appointments/{id}', {
							params: { path: { id: entry.appointment.id } },
							body: { ...body, version: entry.appointment.version },
						}),
					)
				: await call(api.POST('/api/v1/appointments', { body: { ...body, patientId: selected!.id } }));
			open = false;
			await onsaved(saved);
		},
	});

	function submit(event: Event) {
		event.preventDefault();
		patientError = !selected;
		if (patientError) return;
		void form.submit();
	}
</script>

<Dialog.Root bind:open>
	<Dialog.Content class="sm:max-w-lg">
		<Dialog.Header>
			<Dialog.Title>{entry ? m.agenda_edit() : m.agenda_new()}</Dialog.Title>
		</Dialog.Header>
		<form onsubmit={submit} novalidate class="space-y-6">
			<FormAlert message={form.formError} />
			<Field.Group>
				<Field.Field data-invalid={patientError}>
					<Field.Label for="appointment-patient">{m.agenda_patient()}</Field.Label>
					{#if entry}
						<p class="text-sm font-medium">{fullName(entry.patient)}</p>
					{:else}
						<PatientPicker id="appointment-patient" bind:selected invalid={patientError} />
					{/if}
					{#if patientError}<Field.Error>{m.agenda_patient_required()}</Field.Error>{/if}
				</Field.Field>
				<div class="grid grid-cols-2 gap-4">
					<Field.Field data-invalid={!!form.errors.date}>
						<Field.Label for="appointment-date">{m.visits_next_date()}</Field.Label>
						<Input id="appointment-date" type="date" bind:value={form.values.date} aria-invalid={!!form.errors.date} />
						<Field.Error errors={form.fieldErrors('date')} />
					</Field.Field>
					<Field.Field data-invalid={!!form.errors.time}>
						<Field.Label for="appointment-time">{m.visits_next_time()}</Field.Label>
						<Input
							id="appointment-time"
							type="time"
							step={900}
							bind:value={form.values.time}
							aria-invalid={!!form.errors.time}
						/>
						<Field.Error errors={form.fieldErrors('time')} />
					</Field.Field>
				</div>
				<div class="flex flex-wrap items-center gap-2" role="group" aria-label={m.visits_next_duration()}>
					<span class="text-sm text-muted-foreground">{m.visits_next_duration()}</span>
					{#each DURATIONS as minutes (minutes)}
						<Button
							type="button"
							size="sm"
							variant={form.values.durationMin === minutes ? 'secondary' : 'ghost'}
							aria-pressed={form.values.durationMin === minutes}
							onclick={() => (form.values.durationMin = minutes)}
						>
							{m.visits_minutes({ count: minutes })}
						</Button>
					{/each}
				</div>
				<Field.Field data-invalid={!!form.errors.reason}>
					<Field.Label for="appointment-reason">{m.visits_next_reason()}</Field.Label>
					<Input
						id="appointment-reason"
						bind:value={form.values.reason}
						placeholder={m.visits_next_reason_placeholder()}
						autocomplete="off"
					/>
					<Field.Error errors={form.fieldErrors('reason')} />
				</Field.Field>
			</Field.Group>
			<Dialog.Footer>
				<Button type="button" variant="outline" onclick={() => (open = false)}>{m.common_cancel()}</Button>
				<SubmitButton busy={form.submitting}>{m.common_save()}</SubmitButton>
			</Dialog.Footer>
		</form>
	</Dialog.Content>
</Dialog.Root>
