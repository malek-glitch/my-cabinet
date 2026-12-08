<script lang="ts">
	import { invalidate } from '$app/navigation';
	import { page } from '$app/state';
	import { toast } from 'svelte-sonner';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import * as Card from '$lib/components/ui/card';
	import { m } from '$lib/paraglide/messages';
	import { cn } from '$lib/utils';

	const KEY = 'security.idleLockMinutes';
	const CHOICES = [0, 5, 10, 15, 30, 60];

	const current = $derived(Number(page.data.config?.settings[KEY] ?? 15));
	// A value set elsewhere (e.g. 20) still shows as a choice.
	const choices = $derived(CHOICES.includes(current) ? CHOICES : [...CHOICES, current].sort((a, b) => a - b));
	let saving = $state(false);

	async function choose(minutes: number) {
		if (minutes === current || saving) return;
		saving = true;
		try {
			await call(
				api.PUT('/api/v1/admin/settings/{key}', { params: { path: { key: KEY } }, body: { value: String(minutes) } }),
			);
			await invalidate('app:config');
			toast.success(m.idle_lock_saved());
		} catch (error) {
			toast.error(errorMessage(error));
		} finally {
			saving = false;
		}
	}
</script>

<Card.Root>
	<Card.Header>
		<Card.Title id="idle-lock-title">{m.idle_lock_title()}</Card.Title>
		<Card.Description>{m.idle_lock_subtitle()}</Card.Description>
	</Card.Header>
	<Card.Content>
		<div role="radiogroup" aria-labelledby="idle-lock-title" class="flex flex-wrap gap-2">
			{#each choices as minutes (minutes)}
				{@const active = minutes === current}
				<button
					type="button"
					role="radio"
					aria-checked={active}
					disabled={saving}
					onclick={() => choose(minutes)}
					class={cn(
						'h-9 rounded-md border px-3 text-sm font-medium transition-colors outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-60',
						active ? 'border-primary bg-primary text-primary-foreground' : 'bg-background hover:bg-muted',
					)}
				>
					{minutes === 0 ? m.idle_lock_never() : m.idle_lock_minutes({ count: minutes })}
				</button>
			{/each}
		</div>
	</Card.Content>
</Card.Root>
