<script lang="ts">
	import Search from '@lucide/svelte/icons/search';
	import TriangleAlert from '@lucide/svelte/icons/triangle-alert';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { activityLabel, describeDetails, isWarning, subjectHref } from '$lib/activity';
	import PaginationBar from '$lib/components/app/PaginationBar.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import * as Card from '$lib/components/ui/card';
	import { Input } from '$lib/components/ui/input';
	import * as Table from '$lib/components/ui/table';
	import * as Tabs from '$lib/components/ui/tabs';
	import { debounce } from '$lib/debounce';
	import { formatDateTime, formatRelative } from '$lib/i18n/format';
	import { withQuery } from '$lib/navigation';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();

	const groups = [
		{ value: 'all', label: m.activity_filter_all },
		{ value: 'user.', label: m.activity_filter_security },
		{ value: 'patient.', label: m.activity_filter_patients },
		{ value: 'prescription.', label: m.activity_filter_prescriptions },
		{ value: 'admin.', label: m.activity_filter_settings },
	];

	function filter(changes: Record<string, string | null>) {
		void goto(withQuery(page.url, { ...changes, page: null }), { keepFocus: true, noScroll: true, replaceState: true });
	}

	const search = debounce((value: string) => filter({ q: value.trim() }));
</script>

<Seo title={m.settings_activity()} />

<p class="text-sm text-muted-foreground">{m.activity_subtitle()}</p>

<div class="flex flex-wrap items-center gap-3">
	<Tabs.Root
		value={data.filters.action ?? 'all'}
		onValueChange={(value) => filter({ action: value === 'all' ? null : value })}
	>
		<Tabs.List class="flex-wrap">
			{#each groups as group (group.value)}
				<Tabs.Trigger value={group.value}>{group.label()}</Tabs.Trigger>
			{/each}
		</Tabs.List>
	</Tabs.Root>
	<div class="relative w-full sm:ms-auto sm:max-w-xs">
		<Search class="pointer-events-none absolute start-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
		<Input
			type="search"
			class="ps-9"
			placeholder={m.activity_search()}
			aria-label={m.activity_search()}
			value={data.filters.q}
			oninput={(event) => search(event.currentTarget.value)}
		/>
	</div>
</div>

<Card.Root class="py-0">
	<Table.Root>
		<Table.Header>
			<Table.Row>
				<Table.Head>{m.activity_col_when()}</Table.Head>
				<Table.Head>{m.activity_col_event()}</Table.Head>
				<Table.Head>{m.activity_col_subject()}</Table.Head>
				<Table.Head class="hidden lg:table-cell">{m.activity_col_ip()}</Table.Head>
			</Table.Row>
		</Table.Header>
		<Table.Body>
			{#each data.events.items as event (event.id)}
				{@const warning = isWarning(event.action)}
				{@const href = subjectHref(event)}
				{@const details = describeDetails(event.details)}
				<Table.Row>
					<Table.Cell class="whitespace-nowrap text-muted-foreground" title={formatDateTime(event.occurredAt)}>
						{formatRelative(event.occurredAt)}
					</Table.Cell>
					<Table.Cell>
						<span
							class={['inline-flex items-center gap-1.5 font-medium', warning && 'text-destructive']}
							title={event.action}
						>
							{#if warning}<TriangleAlert class="size-4 shrink-0" />{/if}
							{activityLabel(event.action)}
						</span>
						{#if details}
							<p class="mt-0.5 max-w-xs truncate text-xs text-muted-foreground" dir="ltr" title={details}>
								{details}
							</p>
						{/if}
					</Table.Cell>
					<Table.Cell class="max-w-56 truncate" dir="auto">
						{#if event.targetType && event.targetType !== 'user' && event.targetLabel}
							{#if href}
								<a {href} class="hover:underline">{event.targetLabel}</a>
							{:else}
								{event.targetLabel}
							{/if}
						{:else}
							<span class="text-muted-foreground">—</span>
						{/if}
					</Table.Cell>
					<Table.Cell class="hidden font-mono text-xs text-muted-foreground lg:table-cell" dir="ltr">
						{event.ipAddress ?? '—'}
					</Table.Cell>
				</Table.Row>
			{:else}
				<Table.Row>
					<Table.Cell colspan={4} class="h-24 text-center text-muted-foreground">{m.activity_empty()}</Table.Cell>
				</Table.Row>
			{/each}
		</Table.Body>
	</Table.Root>
</Card.Root>

<PaginationBar
	page={data.events.page}
	size={data.events.size}
	totalItems={data.events.totalItems}
	onPageChange={(next) => goto(withQuery(page.url, { page: next || null }))}
/>
