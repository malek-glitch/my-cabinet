<script lang="ts">
	import Archive from '@lucide/svelte/icons/archive';
	import Phone from '@lucide/svelte/icons/phone';
	import Plus from '@lucide/svelte/icons/plus';
	import Search from '@lucide/svelte/icons/search';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import Users from '@lucide/svelte/icons/users';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import PageHeader from '$lib/components/app/PageHeader.svelte';
	import PaginationBar from '$lib/components/app/PaginationBar.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import { fullName } from '$lib/components/patients/schema';
	import { Button } from '$lib/components/ui/button';
	import * as Empty from '$lib/components/ui/empty';
	import { Input } from '$lib/components/ui/input';
	import { debounce } from '$lib/debounce';
	import { ageInYears, formatLocalDate } from '$lib/i18n/format';
	import { withQuery } from '$lib/navigation';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();

	/** Row highlighted by the arrow keys; Enter opens it. */
	let active = $state(0);
	$effect(() => {
		void data.patients;
		active = 0;
	});

	const search = debounce((value: string) => {
		void goto(withQuery(page.url, { q: value.trim(), page: null }), {
			keepFocus: true,
			noScroll: true,
			replaceState: true,
		});
	}, 200);

	function onSearchKeydown(event: KeyboardEvent) {
		const items = data.patients.items;
		if (event.key === 'ArrowDown' && items.length) {
			event.preventDefault();
			active = (active + 1) % items.length;
		} else if (event.key === 'ArrowUp' && items.length) {
			event.preventDefault();
			active = (active - 1 + items.length) % items.length;
		} else if (event.key === 'Enter') {
			event.preventDefault();
			if (items[active]) void goto(`/patients/${items[active].id}`);
			else if (data.q && !data.archived) void goto(`/patients/new?lastName=${encodeURIComponent(data.q)}`);
		}
	}

	const title = $derived(data.archived ? m.patients_archived_title() : m.patients_title());
</script>

<Seo {title} />

<PageHeader {title} description={data.archived ? m.patients_archived_subtitle() : m.patients_subtitle()}>
	{#snippet actions()}
		{#if data.archived}
			<Button variant="outline" href="/patients">{m.patients_show_active()}</Button>
		{:else}
			<Button variant="ghost" href="/patients?archived=true"><Archive />{m.patients_show_archived()}</Button>
			<Button href="/patients/new"><Plus />{m.patients_new()}</Button>
		{/if}
	{/snippet}
</PageHeader>

<div class="mb-4 flex flex-wrap items-center justify-between gap-3">
	<div class="relative w-full sm:max-w-md">
		<Search class="pointer-events-none absolute start-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
		<Input
			id="patient-search"
			type="search"
			class="ps-9"
			placeholder={m.patients_search()}
			aria-label={m.patients_search()}
			aria-controls="patient-results"
			aria-describedby="patient-search-hint"
			autocomplete="off"
			autofocus
			value={data.q}
			oninput={(event) => search(event.currentTarget.value)}
			onkeydown={onSearchKeydown}
		/>
	</div>
	<p class="text-sm text-muted-foreground">{m.patients_count({ count: data.patients.totalItems })}</p>
</div>
<p id="patient-search-hint" class="sr-only">{m.patients_search_shortcut()}</p>

{#if data.patients.items.length === 0}
	<Empty.Root class="border border-dashed">
		<Empty.Header>
			<Empty.Media variant="icon"><Users /></Empty.Media>
			{#if data.q}
				<Empty.Title>{m.patients_no_results({ q: data.q })}</Empty.Title>
			{:else}
				<Empty.Title>{m.patients_empty_title()}</Empty.Title>
				{#if !data.archived}<Empty.Description>{m.patients_empty_body()}</Empty.Description>{/if}
			{/if}
		</Empty.Header>
		{#if !data.archived}
			<Empty.Content>
				<Button href={data.q ? `/patients/new?lastName=${encodeURIComponent(data.q)}` : '/patients/new'}>
					<Plus />{data.q ? m.patients_create_from_search({ q: data.q }) : m.patients_new()}
				</Button>
			</Empty.Content>
		{/if}
	</Empty.Root>
{:else}
	<ul id="patient-results" class="divide-y overflow-hidden rounded-xl border bg-card">
		{#each data.patients.items as patient, index (patient.id)}
			<li>
				<a
					href="/patients/{patient.id}"
					data-active={index === active || undefined}
					class="grid grid-cols-[1fr_auto] items-center gap-x-4 gap-y-1 px-4 py-3 outline-none hover:bg-muted/60 focus-visible:bg-muted data-active:bg-muted sm:grid-cols-[minmax(0,2fr)_minmax(0,1fr)_minmax(0,1fr)]"
					onmouseenter={() => (active = index)}
				>
					<span class="flex min-w-0 items-center gap-2 font-medium">
						<span class="truncate">{fullName(patient)}</span>
						{#if patient.hasObservations}
							<TriangleAlert
								class="size-4 shrink-0 text-amber-600 dark:text-amber-400"
								aria-label={m.patients_observations_flag()}
							/>
						{/if}
					</span>
					<span class="text-end text-sm text-muted-foreground sm:text-start">
						{#if patient.birthDate}
							{m.patients_age({ count: ageInYears(patient.birthDate) })}
							<span class="hidden md:inline">· {formatLocalDate(patient.birthDate)}</span>
						{/if}
					</span>
					<span class="col-span-2 flex items-center gap-1.5 text-sm text-muted-foreground sm:col-span-1">
						{#if patient.phone}
							<Phone class="size-3.5" />
							<span dir="ltr">{patient.phone}</span>
						{/if}
					</span>
				</a>
			</li>
		{/each}
	</ul>
	<div class="mt-6">
		<PaginationBar
			page={data.patients.page}
			size={data.patients.size}
			totalItems={data.patients.totalItems}
			onPageChange={(next) => goto(withQuery(page.url, { page: next || null }))}
		/>
	</div>
{/if}
