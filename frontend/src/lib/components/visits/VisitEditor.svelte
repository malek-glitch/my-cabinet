<script lang="ts">
	import CalendarPlus from '@lucide/svelte/icons/calendar-plus';
	import ClipboardList from '@lucide/svelte/icons/clipboard-list';
	import Pill from '@lucide/svelte/icons/pill';
	import Plus from '@lucide/svelte/icons/plus';
	import Printer from '@lucide/svelte/icons/printer';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import X from '@lucide/svelte/icons/x';
	import { onMount, tick } from 'svelte';
	import type { components } from '$lib/api/schema';
	import { catalog } from '$lib/catalog/catalog.svelte';
	import { rank } from '$lib/catalog/match';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import AutocompleteInput, { type Suggestion } from '$lib/components/catalog/AutocompleteInput.svelte';
	import { fullName } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import { Input } from '$lib/components/ui/input';
	import { Label } from '$lib/components/ui/label';
	import { Spinner } from '$lib/components/ui/spinner';
	import { Switch } from '$lib/components/ui/switch';
	import { Textarea } from '$lib/components/ui/textarea';
	import { ageInYears, formatDateTime, isoDateFromToday, toIsoDate } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import { cn } from '$lib/utils';
	import { createVisitForm, emptyAct, emptyItem, type VisitFormValues } from './visit-form.svelte';

	type Patient = components['schemas']['PatientResponse'];
	type Appointment = components['schemas']['AppointmentResponse'];

	let {
		patient,
		initial,
		bookedAppointment = null,
		cancelHref,
		onSave,
	}: {
		patient: Patient;
		initial: VisitFormValues;
		/** Already booked by this visit (editing): shown instead of the booking form. */
		bookedAppointment?: Appointment | null;
		cancelHref: string;
		/** Saves and returns the visit id; `print` asks for the print view next. */
		onSave: (values: VisitFormValues, print: boolean) => Promise<void>;
	} = $props();

	let printAfterSave = false;
	// Starts from `initial` once: pages render the editor inside {#key visit.id}.
	// svelte-ignore state_referenced_locally
	const form = createVisitForm(initial, (values) => onSave(values, printAfterSave));
	const v = form.values;

	const today = toIsoDate(new Date());
	const DURATIONS = [15, 30, 45, 60, 90];

	// --- Rows: Enter moves on, and adds a row at the end of the list.
	/** Focuses a row field with its text selected: Enter keeps a pre-filled value, typing replaces it. */
	async function focusField(name: string) {
		await tick();
		const field = document.querySelector<HTMLInputElement>(`[data-field="${name}"]`);
		field?.focus();
		field?.select();
	}

	function addAct() {
		v.acts.push(emptyAct());
		void focusField(`acts.${v.acts.length - 1}.teeth`);
	}

	function removeAct(index: number) {
		v.acts.splice(index, 1);
		if (v.acts.length === 0) v.acts.push(emptyAct());
	}

	function addItem() {
		v.items.push(emptyItem());
		void focusField(`items.${v.items.length - 1}.medicine`);
	}

	function removeItem(index: number) {
		v.items.splice(index, 1);
		if (v.items.length === 0) v.items.push(emptyItem());
	}

	/** Enter in a row field: next field of the row, else the next row (created at the end). */
	function onRowEnter(event: KeyboardEvent, list: 'acts' | 'items', index: number, field: string) {
		if (event.key !== 'Enter' || event.isComposing || event.defaultPrevented) return;
		event.preventDefault();
		const order = list === 'acts' ? ['teeth', 'act'] : ['medicine', 'dosage', 'duration'];
		const nextField = order[order.indexOf(field) + 1];
		if (nextField) return void focusField(`${list}.${index}.${nextField}`);
		const rows = list === 'acts' ? v.acts : v.items;
		if (index < rows.length - 1) return void focusField(`${list}.${index + 1}.${order[0]}`);
		if (list === 'acts') addAct();
		else addItem();
	}

	// --- Autocomplete from the catalog (loaded once, searched locally).
	onMount(() => void catalog.ensure().catch(() => undefined));

	function actSuggestions(query: string): Suggestion[] {
		return rank(catalog.acts, query).map((act) => ({ id: act.id, label: act.label, shortcut: act.shortcut }));
	}

	function pickAct(index: number, suggestion: Suggestion) {
		v.acts[index].act = suggestion.label;
		// Picking is like Enter: on to the next row.
		if (index < v.acts.length - 1) void focusField(`acts.${index + 1}.teeth`);
		else addAct();
	}

	/** Medicines and kits share the prescription field; a kit fills several rows at once. */
	const prescriptionEntries = $derived([
		...catalog.medicines.map((medicine) => ({ ...medicine, label: medicine.name, kit: null })),
		...catalog.kits.map((kit) => ({ id: kit.id, label: kit.name, shortcut: kit.shortcut, usageCount: 0, kit })),
	]);

	function medicineSuggestions(query: string): Suggestion[] {
		return rank(prescriptionEntries, query).map((entry) =>
			entry.kit
				? {
						id: `kit:${entry.id}`,
						label: entry.label,
						shortcut: entry.shortcut,
						tag: m.visits_kit_tag(),
						detail: entry.kit.items.map((item) => item.medicine).join(' · '),
					}
				: {
						id: entry.id,
						label: entry.label,
						shortcut: entry.shortcut,
						detail: [entry.defaultDosage, entry.defaultDuration].filter(Boolean).join(' — '),
					},
		);
	}

	async function pickMedicine(index: number, suggestion: Suggestion) {
		const kit = catalog.kits.find((k) => `kit:${k.id}` === suggestion.id);
		if (kit) {
			v.items.splice(index, 1, ...kit.items.map((item) => ({ ...item })));
			addItem();
			return;
		}
		const row = v.items[index];
		const medicine = catalog.medicines.find((entry) => entry.id === suggestion.id);
		row.medicine = suggestion.label;
		if (medicine && !row.dosage) row.dosage = medicine.defaultDosage;
		if (medicine && !row.duration) row.duration = medicine.defaultDuration;
		// The usual dosage is pre-filled and selected: Enter keeps it, typing replaces it.
		await focusField(`items.${index}.dosage`);
	}

	async function togglePrescription(on: boolean) {
		v.hasPrescription = on;
		if (on) void focusField('items.0.medicine');
	}

	// --- Next appointment quick picks, counted from today.
	const QUICK_PICKS = [
		{ label: () => m.visits_next_in_week({ count: 1 }), date: () => isoDateFromToday({ days: 7 }) },
		{ label: () => m.visits_next_in_week({ count: 2 }), date: () => isoDateFromToday({ days: 14 }) },
		{ label: () => m.visits_next_in_week({ count: 3 }), date: () => isoDateFromToday({ days: 21 }) },
		{ label: () => m.visits_next_in_month({ count: 1 }), date: () => isoDateFromToday({ months: 1 }) },
		{ label: () => m.visits_next_in_month({ count: 6 }), date: () => isoDateFromToday({ months: 6 }) },
	];

	function toggleNext(on: boolean) {
		v.hasNext = on;
		if (on && !v.next.date) v.next.date = isoDateFromToday({ days: 7 });
	}

	async function save(print: boolean) {
		printAfterSave = print;
		const saved = await form.submit();
		// The session may have taught the catalog new acts or medicines.
		if (saved) catalog.refreshSoon();
		if (!saved) {
			// Show the first error.
			await tick();
			document.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus();
		}
	}

	function onKeydown(event: KeyboardEvent) {
		if (!(event.ctrlKey || event.metaKey) || event.altKey) return;
		const key = event.key.toLowerCase();
		if (key === 's') {
			event.preventDefault();
			void save(false);
		} else if (key === 'p' && v.hasPrescription) {
			event.preventDefault();
			void save(true);
		}
	}

	const isMac = typeof navigator !== 'undefined' && /Mac|iPhone|iPad/.test(navigator.platform);
	const mod = isMac ? '⌘' : 'Ctrl+';
</script>

<svelte:window onkeydown={onKeydown} />

<form
	novalidate
	class="space-y-4"
	onsubmit={(event) => {
		event.preventDefault();
		void save(false);
	}}
>
	<!-- Who we're treating, and what to watch out for. -->
	<div class="flex flex-wrap items-center gap-x-4 gap-y-2">
		<h1 class="text-2xl font-semibold tracking-tight">{fullName(patient)}</h1>
		{#if patient.birthDate}
			<span class="text-muted-foreground">{m.patients_age({ count: ageInYears(patient.birthDate) })}</span>
		{/if}
	</div>
	{#if patient.observations}
		<div
			class="flex items-start gap-2 rounded-lg border border-amber-500/50 bg-amber-50 px-3 py-2 text-sm dark:border-amber-400/40 dark:bg-amber-950/30"
			role="note"
		>
			<TriangleAlert class="mt-0.5 size-4 shrink-0 text-amber-600 dark:text-amber-400" />
			<p class="whitespace-pre-line">{patient.observations}</p>
		</div>
	{/if}

	<FormAlert message={form.formError} />

	<!-- 1. Interventions -->
	<Card.Root>
		<Card.Header>
			<Card.Title class="flex items-center gap-2"><ClipboardList class="size-5" />{m.visits_acts_title()}</Card.Title>
			<Card.Action>
				<div class="flex items-center gap-2">
					<Label for="visit-date" class="text-sm font-normal text-muted-foreground">{m.visits_date()}</Label>
					<Input
						id="visit-date"
						type="date"
						max={today}
						class="h-8 w-40"
						bind:value={v.date}
						aria-invalid={!!form.error('date')}
					/>
				</div>
			</Card.Action>
		</Card.Header>
		<Card.Content class="space-y-2">
			<div class="hidden grid-cols-[7rem_1fr_2.25rem] gap-2 px-1 text-xs font-medium text-muted-foreground sm:grid">
				<span>{m.visits_teeth()}</span>
				<span>{m.visits_act()}</span>
			</div>
			{#each v.acts as row, index (row)}
				<div class="grid grid-cols-[5.5rem_1fr_2.25rem] items-start gap-2 sm:grid-cols-[7rem_1fr_2.25rem]">
					<div>
						<Input
							data-field="acts.{index}.teeth"
							bind:value={row.teeth}
							placeholder="36 37"
							inputmode="numeric"
							autocomplete="off"
							aria-label={m.visits_teeth_row({ row: index + 1 })}
							aria-invalid={!!form.error(`acts.${index}.teeth`)}
							onkeydown={(event) => onRowEnter(event, 'acts', index, 'teeth')}
						/>
						{#if form.error(`acts.${index}.teeth`)}
							<p class="mt-1 text-xs text-destructive">{form.error(`acts.${index}.teeth`)}</p>
						{/if}
					</div>
					<div>
						<AutocompleteInput
							data-field="acts.{index}.act"
							bind:value={row.act}
							suggest={actSuggestions}
							onpick={(suggestion) => pickAct(index, suggestion)}
							placeholder={m.visits_act_placeholder()}
							aria-label={m.visits_act_row({ row: index + 1 })}
							aria-invalid={!!form.error(`acts.${index}.act`)}
							onkeydown={(event) => onRowEnter(event, 'acts', index, 'act')}
						/>
						{#if form.error(`acts.${index}.act`)}
							<p class="mt-1 text-xs text-destructive">{form.error(`acts.${index}.act`)}</p>
						{/if}
					</div>
					<Button
						type="button"
						variant="ghost"
						size="icon"
						tabindex={-1}
						aria-label={m.visits_remove_row()}
						onclick={() => removeAct(index)}
					>
						<X />
					</Button>
				</div>
			{/each}
			{#if form.error('acts')}<p class="text-sm text-destructive">{form.error('acts')}</p>{/if}
			<div class="flex flex-wrap items-center justify-between gap-2 pt-1">
				<Button type="button" variant="outline" size="sm" onclick={addAct}><Plus />{m.visits_add_act()}</Button>
				<p class="text-xs text-muted-foreground">{m.visits_rows_hint()}</p>
			</div>
			<details class="pt-2" open={!!v.notes}>
				<summary class="cursor-pointer text-sm text-muted-foreground select-none">{m.visits_notes()}</summary>
				<Textarea
					class="mt-2"
					rows={2}
					bind:value={v.notes}
					aria-label={m.visits_notes()}
					aria-invalid={!!form.error('notes')}
				/>
			</details>
		</Card.Content>
	</Card.Root>

	<!-- 2. Prescription -->
	<Card.Root class={cn(!v.hasPrescription && 'py-4')}>
		<Card.Header class={cn(!v.hasPrescription && 'gap-0')}>
			<Card.Title class="flex items-center gap-2">
				<Pill class="size-5" />
				<Label for="has-prescription" class="cursor-pointer text-base">{m.visits_prescription_title()}</Label>
			</Card.Title>
			<Card.Action>
				<Switch id="has-prescription" checked={v.hasPrescription} onCheckedChange={togglePrescription} />
			</Card.Action>
		</Card.Header>
		{#if v.hasPrescription}
			<Card.Content class="space-y-2">
				<div
					class="hidden grid-cols-[minmax(0,2fr)_minmax(0,2fr)_minmax(0,1fr)_2.25rem] gap-2 px-1 text-xs font-medium text-muted-foreground md:grid"
				>
					<span>{m.visits_medicine()}</span>
					<span>{m.visits_dosage()}</span>
					<span>{m.visits_duration()}</span>
				</div>
				{#each v.items as row, index (row)}
					<div
						class="grid grid-cols-[1fr_2.25rem] items-start gap-2 rounded-lg border p-2 md:grid-cols-[minmax(0,2fr)_minmax(0,2fr)_minmax(0,1fr)_2.25rem] md:border-0 md:p-0"
					>
						<div class="col-start-1">
							<AutocompleteInput
								data-field="items.{index}.medicine"
								bind:value={row.medicine}
								suggest={medicineSuggestions}
								onpick={(suggestion) => pickMedicine(index, suggestion)}
								placeholder={m.visits_medicine_placeholder()}
								aria-label={m.visits_medicine_row({ row: index + 1 })}
								aria-invalid={!!form.error(`items.${index}.medicine`)}
								onkeydown={(event) => onRowEnter(event, 'items', index, 'medicine')}
							/>
							{#if form.error(`items.${index}.medicine`)}
								<p class="mt-1 text-xs text-destructive">{form.error(`items.${index}.medicine`)}</p>
							{/if}
						</div>
						<Input
							data-field="items.{index}.dosage"
							class="col-start-1 md:col-start-auto"
							bind:value={row.dosage}
							placeholder={m.visits_dosage_placeholder()}
							autocomplete="off"
							aria-label={m.visits_dosage_row({ row: index + 1 })}
							aria-invalid={!!form.error(`items.${index}.dosage`)}
							onkeydown={(event) => onRowEnter(event, 'items', index, 'dosage')}
						/>
						<Input
							data-field="items.{index}.duration"
							class="col-start-1 md:col-start-auto"
							bind:value={row.duration}
							placeholder={m.visits_duration_placeholder()}
							autocomplete="off"
							aria-label={m.visits_duration_row({ row: index + 1 })}
							aria-invalid={!!form.error(`items.${index}.duration`)}
							onkeydown={(event) => onRowEnter(event, 'items', index, 'duration')}
						/>
						<Button
							type="button"
							variant="ghost"
							size="icon"
							tabindex={-1}
							class="col-start-2 row-start-1 md:col-start-auto md:row-start-auto"
							aria-label={m.visits_remove_row()}
							onclick={() => removeItem(index)}
						>
							<X />
						</Button>
					</div>
				{/each}
				{#if form.error('items')}<p class="text-sm text-destructive">{form.error('items')}</p>{/if}
				<Button type="button" variant="outline" size="sm" onclick={addItem}><Plus />{m.visits_add_item()}</Button>
			</Card.Content>
		{/if}
	</Card.Root>

	<!-- 3. Next appointment -->
	<Card.Root class={cn(!v.hasNext && !bookedAppointment && 'py-4')}>
		<Card.Header class={cn(!v.hasNext && !bookedAppointment && 'gap-0')}>
			<Card.Title class="flex items-center gap-2">
				<CalendarPlus class="size-5" />
				<Label for="has-next" class="cursor-pointer text-base">{m.visits_next_title()}</Label>
			</Card.Title>
			{#if !bookedAppointment}
				<Card.Action>
					<Switch id="has-next" checked={v.hasNext} onCheckedChange={toggleNext} />
				</Card.Action>
			{/if}
		</Card.Header>
		{#if bookedAppointment}
			<Card.Content>
				<p class="text-sm">
					{m.visits_next_booked({ when: formatDateTime(bookedAppointment.startsAt) })}
					{#if bookedAppointment.reason}— {bookedAppointment.reason}{/if}
				</p>
			</Card.Content>
		{:else if v.hasNext}
			<Card.Content class="space-y-4">
				<div class="flex flex-wrap gap-2">
					{#each QUICK_PICKS as pick (pick)}
						{@const date = pick.date()}
						<Button
							type="button"
							size="sm"
							variant={v.next.date === date ? 'default' : 'outline'}
							aria-pressed={v.next.date === date}
							onclick={() => (v.next.date = date)}
						>
							{pick.label()}
						</Button>
					{/each}
				</div>
				<div class="grid gap-3 sm:grid-cols-[10rem_7rem_1fr]">
					<div class="space-y-1">
						<Label for="next-date">{m.visits_next_date()}</Label>
						<Input
							id="next-date"
							type="date"
							min={today}
							bind:value={v.next.date}
							aria-invalid={!!form.error('next.date')}
						/>
					</div>
					<div class="space-y-1">
						<Label for="next-time">{m.visits_next_time()}</Label>
						<Input
							id="next-time"
							type="time"
							step={900}
							bind:value={v.next.time}
							aria-invalid={!!form.error('next.time')}
						/>
					</div>
					<div class="space-y-1">
						<Label for="next-reason">{m.visits_next_reason()}</Label>
						<Input
							id="next-reason"
							bind:value={v.next.reason}
							placeholder={m.visits_next_reason_placeholder()}
							autocomplete="off"
						/>
					</div>
				</div>
				{#if form.error('next.date') || form.error('next.time')}
					<p class="text-sm text-destructive">{form.error('next.date') ?? form.error('next.time')}</p>
				{/if}
				<div class="flex flex-wrap items-center gap-2">
					<span class="text-sm text-muted-foreground">{m.visits_next_duration()}</span>
					{#each DURATIONS as minutes (minutes)}
						<Button
							type="button"
							size="sm"
							variant={v.next.durationMin === minutes ? 'secondary' : 'ghost'}
							aria-pressed={v.next.durationMin === minutes}
							onclick={() => (v.next.durationMin = minutes)}
						>
							{m.visits_minutes({ count: minutes })}
						</Button>
					{/each}
				</div>
			</Card.Content>
		{/if}
	</Card.Root>

	<!-- Always within reach. -->
	<div
		class="sticky bottom-0 z-20 -mx-4 border-t bg-background/95 px-4 py-3 backdrop-blur md:-mx-6 md:px-6 lg:-mx-8 lg:px-8"
	>
		<div class="flex flex-wrap items-center justify-end gap-2">
			<Button variant="ghost" href={cancelHref}>{m.common_cancel()}</Button>
			<Button type="submit" variant={v.hasPrescription ? 'outline' : 'default'} disabled={form.submitting}>
				{#if form.submitting}<Spinner />{/if}
				{m.common_save()}
				<kbd class="ms-1 hidden text-xs opacity-60 sm:inline">{mod}S</kbd>
			</Button>
			{#if v.hasPrescription}
				<Button type="button" disabled={form.submitting} onclick={() => save(true)}>
					<Printer />
					{m.visits_save_print()}
					<kbd class="ms-1 hidden text-xs opacity-60 sm:inline">{mod}P</kbd>
				</Button>
			{/if}
		</div>
	</div>
</form>
