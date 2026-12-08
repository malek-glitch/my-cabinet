<script lang="ts">
	import Pencil from '@lucide/svelte/icons/pencil';
	import Plus from '@lucide/svelte/icons/plus';
	import Search from '@lucide/svelte/icons/search';
	import Trash2 from '@lucide/svelte/icons/trash-2';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import { catalog, type ActTemplate, type MedicineTemplate, type PrescriptionKit } from '$lib/catalog/catalog.svelte';
	import { fold } from '$lib/catalog/match';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import ActForm from '$lib/components/catalog/ActForm.svelte';
	import KitForm from '$lib/components/catalog/KitForm.svelte';
	import MedicineForm from '$lib/components/catalog/MedicineForm.svelte';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import { Input } from '$lib/components/ui/input';
	import * as Table from '$lib/components/ui/table';
	import * as Tabs from '$lib/components/ui/tabs';
	import { m } from '$lib/paraglide/messages';

	type Tab = 'acts' | 'medicines' | 'kits';
	let tab = $state<Tab>('acts');
	let filter = $state('');

	/** Most used first: those are the ones worth a shortcut. */
	const byUse = <T extends { usageCount: number }>(a: T, b: T) => b.usageCount - a.usageCount;
	const matches = (...fields: (string | null | undefined)[]) =>
		!filter.trim() || fields.some((field) => field && fold(field).includes(fold(filter)));

	const acts = $derived(catalog.acts.filter((a) => matches(a.label, a.shortcut)).toSorted(byUse));
	const medicines = $derived(catalog.medicines.filter((x) => matches(x.name, x.shortcut)).toSorted(byUse));
	const kits = $derived(catalog.kits.filter((k) => matches(k.name, k.shortcut, ...k.items.map((i) => i.medicine))));

	// One dialog at a time; `editing` null = new entry. `formKey` restarts the form on each open.
	let dialog = $state<Tab | null>(null);
	let editing = $state<ActTemplate | MedicineTemplate | PrescriptionKit | null>(null);
	let formKey = $state(0);

	function openDialog(kind: Tab, entry: ActTemplate | MedicineTemplate | PrescriptionKit | null = null) {
		editing = entry;
		dialog = kind;
		formKey += 1;
	}

	async function saved() {
		toast.success(m.catalog_saved());
		await catalog.refresh();
	}

	let deleting = $state<{ kind: Tab; id: string; label: string } | null>(null);
	let confirmingDelete = $state(false);
	async function remove() {
		if (!deleting) return;
		const { kind, id } = deleting;
		try {
			if (kind === 'acts') await call(api.DELETE('/api/v1/catalog/acts/{id}', { params: { path: { id } } }));
			if (kind === 'medicines') await call(api.DELETE('/api/v1/catalog/medicines/{id}', { params: { path: { id } } }));
			if (kind === 'kits') await call(api.DELETE('/api/v1/catalog/kits/{id}', { params: { path: { id } } }));
		} catch (error) {
			toast.error(errorMessage(error));
			throw error;
		}
		toast.success(m.catalog_deleted());
		await catalog.refresh();
	}
</script>

<Seo title={m.settings_catalog()} />

{#snippet shortcutCell(shortcut: string | null | undefined)}
	{#if shortcut}<kbd class="rounded border bg-muted px-1.5 py-0.5 font-mono text-xs">{shortcut}</kbd>{/if}
{/snippet}

{#snippet actions(kind: Tab, entry: ActTemplate | MedicineTemplate | PrescriptionKit, label: string)}
	<div class="flex justify-end">
		<Button variant="ghost" size="icon" aria-label={m.common_edit()} onclick={() => openDialog(kind, entry)}>
			<Pencil />
		</Button>
		<Button
			variant="ghost"
			size="icon"
			aria-label={m.common_delete()}
			onclick={() => {
				deleting = { kind, id: entry.id, label };
				confirmingDelete = true;
			}}
		>
			<Trash2 />
		</Button>
	</div>
{/snippet}

<Card.Root>
	<Card.Header>
		<Card.Title>{m.catalog_title()}</Card.Title>
		<Card.Description>{m.catalog_subtitle()}</Card.Description>
	</Card.Header>
	<Card.Content>
		<Tabs.Root bind:value={tab}>
			<div class="mb-4 flex flex-wrap items-center justify-between gap-3">
				<Tabs.List>
					<Tabs.Trigger value="acts">{m.catalog_tab_acts({ count: catalog.acts.length })}</Tabs.Trigger>
					<Tabs.Trigger value="medicines">{m.catalog_tab_medicines({ count: catalog.medicines.length })}</Tabs.Trigger>
					<Tabs.Trigger value="kits">{m.catalog_tab_kits({ count: catalog.kits.length })}</Tabs.Trigger>
				</Tabs.List>
				<div class="flex gap-2">
					<div class="relative">
						<Search
							class="pointer-events-none absolute start-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
						/>
						<Input type="search" class="w-56 ps-9" placeholder={m.common_search()} bind:value={filter} />
					</div>
					<Button onclick={() => openDialog(tab)}><Plus />{m.catalog_add()}</Button>
				</div>
			</div>

			<Tabs.Content value="acts">
				<Table.Root>
					<Table.Header>
						<Table.Row>
							<Table.Head>{m.catalog_act_label()}</Table.Head>
							<Table.Head class="w-32">{m.catalog_shortcut()}</Table.Head>
							<Table.Head class="w-28 text-end">{m.catalog_uses()}</Table.Head>
							<Table.Head class="w-24"><span class="sr-only">{m.common_actions()}</span></Table.Head>
						</Table.Row>
					</Table.Header>
					<Table.Body>
						{#each acts as act (act.id)}
							<Table.Row>
								<Table.Cell class="whitespace-normal">{act.label}</Table.Cell>
								<Table.Cell>{@render shortcutCell(act.shortcut)}</Table.Cell>
								<Table.Cell class="text-end tabular-nums">{act.usageCount}</Table.Cell>
								<Table.Cell>{@render actions('acts', act, act.label)}</Table.Cell>
							</Table.Row>
						{/each}
					</Table.Body>
				</Table.Root>
			</Tabs.Content>

			<Tabs.Content value="medicines">
				<Table.Root>
					<Table.Header>
						<Table.Row>
							<Table.Head>{m.visits_medicine()}</Table.Head>
							<Table.Head>{m.catalog_default_dosage()}</Table.Head>
							<Table.Head class="w-32">{m.catalog_shortcut()}</Table.Head>
							<Table.Head class="w-28 text-end">{m.catalog_uses()}</Table.Head>
							<Table.Head class="w-24"><span class="sr-only">{m.common_actions()}</span></Table.Head>
						</Table.Row>
					</Table.Header>
					<Table.Body>
						{#each medicines as medicine (medicine.id)}
							<Table.Row>
								<Table.Cell class="font-medium whitespace-normal">{medicine.name}</Table.Cell>
								<Table.Cell class="whitespace-normal text-muted-foreground">
									{[medicine.defaultDosage, medicine.defaultDuration].filter(Boolean).join(' — ')}
								</Table.Cell>
								<Table.Cell>{@render shortcutCell(medicine.shortcut)}</Table.Cell>
								<Table.Cell class="text-end tabular-nums">{medicine.usageCount}</Table.Cell>
								<Table.Cell>{@render actions('medicines', medicine, medicine.name)}</Table.Cell>
							</Table.Row>
						{/each}
					</Table.Body>
				</Table.Root>
			</Tabs.Content>

			<Tabs.Content value="kits">
				<p class="mb-3 text-sm text-muted-foreground">{m.catalog_kits_hint()}</p>
				<Table.Root>
					<Table.Header>
						<Table.Row>
							<Table.Head>{m.catalog_kit_name()}</Table.Head>
							<Table.Head>{m.catalog_kit_items()}</Table.Head>
							<Table.Head class="w-32">{m.catalog_shortcut()}</Table.Head>
							<Table.Head class="w-24"><span class="sr-only">{m.common_actions()}</span></Table.Head>
						</Table.Row>
					</Table.Header>
					<Table.Body>
						{#each kits as kit (kit.id)}
							<Table.Row>
								<Table.Cell class="font-medium whitespace-normal">{kit.name}</Table.Cell>
								<Table.Cell class="whitespace-normal text-muted-foreground">
									{kit.items.map((item) => item.medicine).join(' · ')}
								</Table.Cell>
								<Table.Cell>{@render shortcutCell(kit.shortcut)}</Table.Cell>
								<Table.Cell>{@render actions('kits', kit, kit.name)}</Table.Cell>
							</Table.Row>
						{/each}
					</Table.Body>
				</Table.Root>
			</Tabs.Content>
		</Tabs.Root>
	</Card.Content>
</Card.Root>

{#key formKey}
	{#if dialog === 'acts'}
		<ActForm open={true} entry={editing as ActTemplate | null} onsaved={saved} />
	{:else if dialog === 'medicines'}
		<MedicineForm open={true} entry={editing as MedicineTemplate | null} onsaved={saved} />
	{:else if dialog === 'kits'}
		<KitForm open={true} entry={editing as PrescriptionKit | null} onsaved={saved} />
	{/if}
{/key}

<ConfirmDialog
	bind:open={confirmingDelete}
	title={m.catalog_delete_title({ label: deleting?.label ?? '' })}
	description={m.catalog_delete_body()}
	confirmLabel={m.common_delete()}
	onConfirm={remove}
/>
