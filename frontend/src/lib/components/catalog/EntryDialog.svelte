<script lang="ts">
	import type { Snippet } from 'svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { Button } from '$lib/components/ui/button';
	import * as Dialog from '$lib/components/ui/dialog';
	import { m } from '$lib/paraglide/messages';

	let {
		open = $bindable(false),
		title,
		formError,
		submitting,
		onsubmit,
		children,
		wide = false,
	}: {
		open?: boolean;
		title: string;
		formError: string | null;
		submitting: boolean;
		onsubmit: (event: Event) => void;
		children: Snippet;
		wide?: boolean;
	} = $props();
</script>

<Dialog.Root bind:open>
	<Dialog.Content class={wide ? 'sm:max-w-3xl' : 'sm:max-w-lg'}>
		<Dialog.Header>
			<Dialog.Title>{title}</Dialog.Title>
		</Dialog.Header>
		<form {onsubmit} novalidate class="space-y-6">
			<FormAlert message={formError} />
			{@render children()}
			<Dialog.Footer>
				<Button type="button" variant="outline" onclick={() => (open = false)}>{m.common_cancel()}</Button>
				<SubmitButton busy={submitting}>{m.common_save()}</SubmitButton>
			</Dialog.Footer>
		</form>
	</Dialog.Content>
</Dialog.Root>
