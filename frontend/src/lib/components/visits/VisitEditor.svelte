<script lang="ts">
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import CalendarPlus from '@lucide/svelte/icons/calendar-plus';
	import ClipboardList from '@lucide/svelte/icons/clipboard-list';
	import NotebookPen from '@lucide/svelte/icons/notebook-pen';
	import Pill from '@lucide/svelte/icons/pill';
	import Plus from '@lucide/svelte/icons/plus';
	import Printer from '@lucide/svelte/icons/printer';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import X from '@lucide/svelte/icons/x';
	import { onMount, tick, type Snippet } from 'svelte';
	import type { components } from '$lib/api/schema';
	import { catalog } from '$lib/catalog/catalog.svelte';
	import { fold, rank } from '$lib/catalog/match';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import AutocompleteInput, { type Suggestion } from '$lib/components/catalog/AutocompleteInput.svelte';
	import { fullName } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import { Input } from '$lib/components/ui/input';
	import { Label } from '$lib/components/ui/label';
	import { Spinner } from '$lib/components/ui/spinner';
	import { Textarea } from '$lib/components/ui/textarea';
	import { ageInYears, formatDateTime, isoDateFromToday, toIsoDate } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import { cn } from '$lib/utils';
	import { formatTeeth } from './teeth';
	import { createVisitForm, emptyAct, emptyItem, type VisitFormValues } from './visit-form.svelte';

	type Patient = components['schemas']['PatientResponse'];
	type Appointment = components['schemas']['AppointmentResponse'];

	let {
		patient,
		initial,
		bookedAppointment = null,
		cancelHref,
		actions,
		onSave,
	}: {
		patient: Patient;
		initial: VisitFormValues;
		/** Already booked by this visit (editing): shown instead of the booking form. */
		bookedAppointment?: Appointment | null;
		cancelHref: string;
		/** Extra buttons in the header (e.g. delete). */
		actions?: Snippet;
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
	let showNotes = $state(!!v.notes);

	// --- Fields are found by `data-field` so focus can move between rows.
	/** Focuses a field with its text selected: Enter keeps a pre-filled value, typing replaces it. */
	async function focusField(name: string, select = true) {
		await tick();
		const field = document.querySelector<HTMLInputElement>(`[data-field="${name}"]`);
		field?.focus();
		if (select) field?.select();
	}

	// --- Acts: one field per line, and always an empty line at the end to type the next one.
	function ensureTrailingAct() {
		const last = v.acts.at(-1);
		if (!last || last.act.trim()) v.acts.push(emptyAct());
	}
	ensureTrailingAct();

	const filledActs = $derived(v.acts.filter((row) => row.act.trim()).length);

	function removeAct(index: number) {
		v.acts.splice(index, 1);
		ensureTrailingAct();
	}

	function onActKeydown(event: KeyboardEvent, index: number) {
		if (event.isComposing || event.defaultPrevented) return;
		const row = v.acts[index];
		if (event.key === 'Enter') {
			event.preventDefault();
			if (row.act.trim()) void focusField(`acts.${index + 1}.act`);
		} else if (event.key === 'Backspace' && !row.act && index > 0) {
			// Backspace on an empty line goes back to the previous one.
			event.preventDefault();
			if (index < v.acts.length - 1) v.acts.splice(index, 1);
			void focusField(`acts.${index - 1}.act`, false);
		}
	}

	function pickAct(index: number, suggestion: Suggestion) {
		v.acts[index].act = suggestion.label;
		ensureTrailingAct();
		void focusField(`acts.${index + 1}.act`);
	}

	/** The acts used most, one click away (a session usually has two or three). */
	const frequentActs = $derived.by(() => {
		const taken = new Set(v.acts.map((row) => fold(row.act.trim())));
		return [...catalog.acts]
			.sort((a, b) => (b.usageCount ?? 0) - (a.usageCount ?? 0))
			.filter((act) => !taken.has(fold(act.label)))
			.slice(0, 6);
	});

	function addFrequent(label: string) {
		const blank = v.acts.findIndex((row) => !row.act.trim());
		v.acts[blank].act = label;
		ensureTrailingAct();
		void focusField(`acts.${v.acts.length - 1}.act`);
	}

	// --- Autocomplete from the catalog (loaded once, searched locally).
	onMount(() => {
		void catalog.ensure().catch(() => undefined);
		// A new session starts typing right away.
		if (filledActs === 0) void focusField('acts.0.act');
	});

	function actSuggestions(query: string): Suggestion[] {
		return rank(catalog.acts, query).map((act) => ({ id: act.id, label: act.label, shortcut: act.shortcut }));
	}

	// --- Prescription rows: Enter walks medicine → dosage → duration → next row.
	const ITEM_FIELDS = ['medicine', 'dosage', 'duration'] as const;

	function addItem() {
		v.items.push(emptyItem());
		void focusField(`items.${v.items.length - 1}.medicine`);
	}

	function removeItem(index: number) {
		v.items.splice(index, 1);
		if (v.items.length === 0) v.items.push(emptyItem());
	}

	function onItemEnter(event: KeyboardEvent, index: number, field: (typeof ITEM_FIELDS)[number]) {
		if (event.key !== 'Enter' || event.isComposing || event.defaultPrevented) return;
		event.preventDefault();
		const nextField = ITEM_FIELDS[ITEM_FIELDS.indexOf(field) + 1];
		if (nextField) return void focusField(`items.${index}.${nextField}`);
		if (index < v.items.length - 1) return void focusField(`items.${index + 1}.medicine`);
		addItem();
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

	function applyKit(kitId: string, index = v.items.findIndex((row) => !row.medicine.trim())) {
		const kit = catalog.kits.find((k) => k.id === kitId);
		if (!kit) return;
		const at = index < 0 ? v.items.length : index;
		v.items.splice(at, index < 0 ? 0 : 1, ...kit.items.map((item) => ({ ...item })));
		addItem();
	}

	async function pickMedicine(index: number, suggestion: Suggestion) {
		if (suggestion.id.startsWith('kit:')) return applyKit(suggestion.id.slice('kit:'.length), index);
		const row = v.items[index];
		const medicine = catalog.medicines.find((entry) => entry.id === suggestion.id);
		row.medicine = suggestion.label;
		if (medicine && !row.dosage) row.dosage = medicine.defaultDosage;
		if (medicine && !row.duration) row.duration = medicine.defaultDuration;
		// The usual dosage is pre-filled and selected: Enter keeps it, typing replaces it.
		await focusField(`items.${index}.dosage`);
	}

	const prescriptionEmpty = $derived(v.items.every((row) => !row.medicine.trim()));

	function setPrescription(on: boolean) {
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

	function setNext(on: boolean) {
		v.hasNext = on;
		if (on && !v.next.date) v.next.date = isoDateFromToday({ days: 7 });
	}

	async function save(print: boolean) {
		printAfterSave = print;
		const saved = await form.submit();
		// The session may have taught the catalog new acts or medicines.
		if (saved) return catalog.refreshSoon();
		ensureTrailingAct();
		// Show the first error.
		await tick();
		document.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus();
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

	const addButton =
		'group flex w-full items-center gap-3 rounded-xl border-2 border-dashed border-primary/30 bg-card/70 px-4 py-3 text-start transition-colors hover:border-primary hover:bg-primary/5 outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50';
</script>

<svelte:window onkeydown={onKeydown} />

<form
	novalidate
	class="mx-auto w-full max-w-6xl space-y-4"
	onsubmit={(event) => {
		event.preventDefault();
		void save(false);
	}}
>
	<!-- Who we're treating, when, and what to watch out for. -->
	<header class="flex flex-wrap items-end justify-between gap-3">
		<div class="min-w-0">
			<a
				href={cancelHref}
				class="inline-flex items-center gap-1 text-sm text-muted-foreground transition-colors hover:text-foreground"
			>
				<ArrowLeft class="size-4 rtl:rotate-180" />{m.visits_back()}
			</a>
			<h1 class="mt-1 text-2xl font-semibold tracking-tight">
				{fullName(patient)}
				{#if patient.birthDate}
					<span class="text-base font-normal text-muted-foreground"
						>· {m.patients_age({ count: ageInYears(patient.birthDate) })}</span
					>
				{/if}
			</h1>
		</div>
		<div class="flex items-center gap-2">
			{@render actions?.()}
			<Label for="visit-date" class="text-sm font-normal whitespace-nowrap text-muted-foreground"
				>{m.visits_date_label()}</Label
			>
			<Input
				id="visit-date"
				type="date"
				max={today}
				class="h-9 w-40"
				bind:value={v.date}
				aria-invalid={!!form.error('date')}
			/>
		</div>
	</header>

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

	<div class="grid items-start gap-4 lg:grid-cols-[minmax(0,1.15fr)_minmax(0,1fr)]">
		<!-- 1. What was done (left) -->
		<Card.Root class="min-w-0 gap-4">
			<Card.Header>
				<Card.Title class="flex items-center gap-2"
					><ClipboardList class="size-5 text-primary-strong" />{m.visits_acts_title()}</Card.Title
				>
				<Card.Description>{m.visits_rows_hint()}</Card.Description>
			</Card.Header>
			<Card.Content class="space-y-3">
				<ol class="space-y-2">
					{#each v.acts as row, index (row)}
						{@const filled = !!row.act.trim()}
						{@const error = form.error(`acts.${index}.act`) ?? form.error(`acts.${index}.teeth`)}
						<li class="group flex items-start gap-2">
							<span
								class={cn(
									'mt-1.5 grid size-6 shrink-0 place-items-center rounded-full text-xs font-medium',
									filled ? 'bg-primary/15 text-primary-strong' : 'text-muted-foreground',
								)}
								aria-hidden="true"
							>
								{#if filled}{index + 1}{:else}<Plus class="size-4" />{/if}
							</span>
							<div class="min-w-0 flex-1">
								<div class="flex items-center gap-2">
									{#if row.teeth}
										<span
											class="shrink-0 rounded-md bg-muted px-2 py-1 text-xs font-medium text-muted-foreground"
											title={m.visits_teeth()}>{formatTeeth(row.teeth.replaceAll(' ', ','))}</span
										>
									{/if}
									<div class="min-w-0 flex-1">
										<AutocompleteInput
											data-field="acts.{index}.act"
											bind:value={row.act}
											suggest={actSuggestions}
											onpick={(suggestion) => pickAct(index, suggestion)}
											oninput={ensureTrailingAct}
											placeholder={index === 0 ? m.visits_act_placeholder() : m.visits_act_more_placeholder()}
											aria-label={m.visits_act_row({ row: index + 1 })}
											aria-invalid={!!error}
											class={cn(!filled && index > 0 && 'border-dashed shadow-none')}
											onkeydown={(event) => onActKeydown(event, index)}
										/>
									</div>
								</div>
								{#if error}<p class="mt-1 text-xs text-destructive">{error}</p>{/if}
							</div>
							{#if filled}
								<Button
									type="button"
									variant="ghost"
									size="icon"
									tabindex={-1}
									class="text-muted-foreground opacity-60 group-hover:opacity-100"
									aria-label={m.visits_remove_row()}
									onclick={() => removeAct(index)}
								>
									<X />
								</Button>
							{:else}
								<span class="size-9 shrink-0"></span>
							{/if}
						</li>
					{/each}
				</ol>
				{#if form.error('acts')}<p class="text-sm text-destructive">{form.error('acts')}</p>{/if}

				{#if frequentActs.length}
					<div class="flex flex-wrap items-center gap-1.5 ps-8" role="group" aria-labelledby="frequent-acts">
						<span id="frequent-acts" class="me-1 text-xs text-muted-foreground">{m.visits_frequent()}</span>
						{#each frequentActs as act (act.id)}
							<button
								type="button"
								class="rounded-full border bg-background px-2.5 py-0.5 text-xs transition-colors outline-none hover:border-primary hover:bg-primary/5 focus-visible:ring-[3px] focus-visible:ring-ring/50"
								onclick={() => addFrequent(act.label)}
							>
								{act.label}
							</button>
						{/each}
					</div>
				{/if}

				<div class="ps-8">
					{#if showNotes}
						<Label for="visit-notes" class="mb-1.5 text-sm font-normal text-muted-foreground">{m.visits_notes()}</Label>
						<Textarea
							id="visit-notes"
							rows={2}
							bind:value={v.notes}
							aria-invalid={!!form.error('notes')}
							onfocusout={() => (showNotes = !!v.notes.trim())}
						/>
					{:else}
						<button
							type="button"
							class="inline-flex items-center gap-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground"
							onclick={async () => {
								showNotes = true;
								await tick();
								document.getElementById('visit-notes')?.focus();
							}}
						>
							<NotebookPen class="size-4" />{m.visits_add_note()}
						</button>
					{/if}
				</div>
			</Card.Content>
		</Card.Root>

		<!-- 2. Prescription and next appointment (right): a card when used, else a button to add it. -->
		<div class="min-w-0 space-y-4">
			{#if v.hasPrescription}
				<Card.Root class="gap-4">
					<Card.Header>
						<Card.Title class="flex items-center gap-2"
							><Pill class="size-5 text-primary-strong" />{m.visits_prescription_title()}</Card.Title
						>
						<Card.Action>
							<Button type="button" variant="ghost" size="sm" onclick={() => setPrescription(false)}>
								<X />{m.visits_remove_section()}
							</Button>
						</Card.Action>
					</Card.Header>
					<Card.Content class="space-y-2">
						{#if prescriptionEmpty && catalog.kits.length}
							<div class="flex flex-wrap items-center gap-1.5 pb-1">
								<span class="me-1 text-xs text-muted-foreground">{m.visits_kits()}</span>
								{#each catalog.kits as kit (kit.id)}
									<button
										type="button"
										class="rounded-full border bg-background px-2.5 py-0.5 text-xs transition-colors outline-none hover:border-primary hover:bg-primary/5 focus-visible:ring-[3px] focus-visible:ring-ring/50"
										title={kit.items.map((item) => item.medicine).join(' · ')}
										onclick={() => applyKit(kit.id)}
									>
										{kit.name}
									</button>
								{/each}
							</div>
						{/if}
						{#each v.items as row, index (row)}
							<div
								class="grid grid-cols-[minmax(0,1fr)_7.5rem_2.25rem] items-start gap-2 rounded-lg border bg-muted/50 p-2"
							>
								<div class="col-span-2">
									<AutocompleteInput
										data-field="items.{index}.medicine"
										bind:value={row.medicine}
										suggest={medicineSuggestions}
										onpick={(suggestion) => pickMedicine(index, suggestion)}
										placeholder={m.visits_medicine_placeholder()}
										aria-label={m.visits_medicine_row({ row: index + 1 })}
										aria-invalid={!!form.error(`items.${index}.medicine`)}
										onkeydown={(event) => onItemEnter(event, index, 'medicine')}
									/>
									{#if form.error(`items.${index}.medicine`)}
										<p class="mt-1 text-xs text-destructive">{form.error(`items.${index}.medicine`)}</p>
									{/if}
								</div>
								<Input
									data-field="items.{index}.dosage"
									class="col-start-1"
									bind:value={row.dosage}
									placeholder={m.visits_dosage_placeholder()}
									autocomplete="off"
									aria-label={m.visits_dosage_row({ row: index + 1 })}
									aria-invalid={!!form.error(`items.${index}.dosage`)}
									onkeydown={(event) => onItemEnter(event, index, 'dosage')}
								/>
								<Input
									data-field="items.{index}.duration"
									bind:value={row.duration}
									placeholder={m.visits_duration_placeholder()}
									autocomplete="off"
									aria-label={m.visits_duration_row({ row: index + 1 })}
									aria-invalid={!!form.error(`items.${index}.duration`)}
									onkeydown={(event) => onItemEnter(event, index, 'duration')}
								/>
								<Button
									type="button"
									variant="ghost"
									size="icon"
									tabindex={-1}
									class="col-start-3 row-start-1 text-muted-foreground"
									aria-label={m.visits_remove_row()}
									onclick={() => removeItem(index)}
								>
									<X />
								</Button>
							</div>
						{/each}
						{#if form.error('items')}<p class="text-sm text-destructive">{form.error('items')}</p>{/if}
						<Button type="button" variant="ghost" size="sm" class="text-muted-foreground" onclick={addItem}>
							<Plus />{m.visits_add_item()}
						</Button>
					</Card.Content>
				</Card.Root>
			{:else}
				<button type="button" class={addButton} onclick={() => setPrescription(true)}>
					<span
						class="grid size-9 shrink-0 place-items-center rounded-lg bg-primary/10 text-primary-strong group-hover:bg-primary/20"
					>
						<Pill class="size-5" />
					</span>
					<span class="min-w-0">
						<span class="block text-sm font-medium">{m.visits_add_prescription()}</span>
						<span class="block truncate text-xs text-muted-foreground">{m.visits_add_prescription_hint()}</span>
					</span>
				</button>
			{/if}

			<!-- 3. Next appointment -->
			{#if bookedAppointment}
				<div class="flex items-center gap-3 rounded-xl border bg-card px-4 py-3 text-sm">
					<CalendarPlus class="size-5 text-primary-strong" />
					<p>
						{m.visits_next_booked({ when: formatDateTime(bookedAppointment.startsAt) })}
						{#if bookedAppointment.reason}— {bookedAppointment.reason}{/if}
					</p>
				</div>
			{:else if v.hasNext}
				<Card.Root class="gap-4">
					<Card.Header>
						<Card.Title class="flex items-center gap-2"
							><CalendarPlus class="size-5 text-primary-strong" />{m.visits_next_title()}</Card.Title
						>
						<Card.Action>
							<Button type="button" variant="ghost" size="sm" onclick={() => setNext(false)}>
								<X />{m.visits_remove_section()}
							</Button>
						</Card.Action>
					</Card.Header>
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
						<div class="grid grid-cols-2 gap-3">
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
							<div class="col-span-2 space-y-1">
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
				</Card.Root>
			{:else}
				<button type="button" class={addButton} onclick={() => setNext(true)}>
					<span
						class="grid size-9 shrink-0 place-items-center rounded-lg bg-primary/10 text-primary-strong group-hover:bg-primary/20"
					>
						<CalendarPlus class="size-5" />
					</span>
					<span class="min-w-0">
						<span class="block text-sm font-medium">{m.visits_add_next()}</span>
						<span class="block truncate text-xs text-muted-foreground">{m.visits_add_next_hint()}</span>
					</span>
				</button>
			{/if}
		</div>
	</div>

	<!-- Always within reach. -->
	<div class="sticky bottom-0 z-20 border-t bg-background/95 py-3 backdrop-blur">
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
