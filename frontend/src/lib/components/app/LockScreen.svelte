<script lang="ts">
	import Lock from '@lucide/svelte/icons/lock';
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import { idleLock } from '$lib/auth/idle-lock.svelte';
	import { session } from '$lib/auth/session.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import PasswordInput from '$lib/components/app/PasswordInput.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { Button } from '$lib/components/ui/button';
	import * as Field from '$lib/components/ui/field';
	import { createForm } from '$lib/forms/form.svelte';
	import { anyPassword } from '$lib/forms/schemas';
	import { m } from '$lib/paraglide/messages';

	const form = createForm({
		schema: z.object({ password: anyPassword() }),
		initial: { password: '' },
		onSubmit: async (values) => {
			await call(api.POST('/api/v1/me/verify-password', { body: values }));
			form.reset();
			idleLock.unlock();
		},
	});
</script>

<!-- Opaque on purpose: nothing of the file underneath shows through. -->
<div
	class="fixed inset-0 z-[100] flex items-center justify-center bg-background p-4"
	role="dialog"
	aria-modal="true"
	aria-labelledby="lock-title"
>
	<div class="w-full max-w-sm space-y-6 text-center">
		<div class="mx-auto grid size-14 place-items-center rounded-full bg-muted"><Lock class="size-6" /></div>
		<div class="space-y-1">
			<h1 id="lock-title" class="text-xl font-semibold">{m.lock_title()}</h1>
			<p class="text-sm text-muted-foreground">{m.lock_subtitle({ name: session.user?.fullName ?? '' })}</p>
		</div>
		<form onsubmit={form.submit} novalidate class="space-y-4 text-start">
			<FormAlert message={form.formError} />
			<Field.Field data-invalid={!!form.errors.password}>
				<Field.Label for="unlock-password">{m.auth_password()}</Field.Label>
				<PasswordInput
					id="unlock-password"
					autocomplete="current-password"
					bind:value={form.values.password}
					aria-invalid={!!form.errors.password}
					autofocus
				/>
				<Field.Error errors={form.fieldErrors('password')} />
			</Field.Field>
			<SubmitButton class="w-full" busy={form.submitting}>{m.lock_unlock()}</SubmitButton>
		</form>
		<Button variant="link" onclick={() => session.signOut()}>{m.nav_sign_out()}</Button>
	</div>
</div>
