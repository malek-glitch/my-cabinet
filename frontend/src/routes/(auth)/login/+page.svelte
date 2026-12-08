<script lang="ts">
	import ShieldCheck from '@lucide/svelte/icons/shield-check';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import { ApiError } from '$lib/api/errors';
	import { session } from '$lib/auth/session.svelte';
	import AuthCard from '$lib/components/app/AuthCard.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import PasswordInput from '$lib/components/app/PasswordInput.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { Button } from '$lib/components/ui/button';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { anyPassword, email } from '$lib/forms/schemas';
	import { safeRedirect } from '$lib/navigation';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();

	/** Second step, when the account has two-factor sign-in. */
	let needsCode = $state(false);

	const form = createForm({
		schema: z.object({ email: email(), password: anyPassword(), code: z.string() }),
		initial: { email: '', password: '', code: '' },
		onSubmit: async (values) => {
			try {
				const body = { email: values.email, password: values.password, code: needsCode ? values.code : undefined };
				session.signIn(await call(api.POST('/api/v1/auth/login', { body })));
			} catch (error) {
				if (error instanceof ApiError && error.code === 'auth.totp_required') {
					needsCode = true;
					return;
				}
				if (error instanceof ApiError && error.code === 'auth.totp_invalid') form.values.code = '';
				throw error;
			}
			await goto(safeRedirect(page.url.searchParams.get('redirect')), { replaceState: true });
		},
	});
</script>

<Seo title={m.auth_login_submit()} />

<AuthCard
	title={needsCode ? m.auth_totp_title() : m.auth_login_title({ app: data.config.appName })}
	description={needsCode ? m.auth_totp_subtitle() : m.auth_login_subtitle()}
>
	<form onsubmit={form.submit} novalidate class="space-y-6">
		<FormAlert message={form.formError} />
		{#if needsCode}
			<Field.Field>
				<Field.Label for="code" class="flex items-center gap-2"
					><ShieldCheck class="size-4" />{m.auth_totp_code()}</Field.Label
				>
				<Input
					id="code"
					inputmode="numeric"
					autocomplete="one-time-code"
					maxlength={6}
					class="text-center font-mono text-lg tracking-[0.5em]"
					bind:value={form.values.code}
					autofocus
					required
				/>
			</Field.Field>
			<SubmitButton class="w-full" busy={form.submitting}>{m.auth_totp_submit()}</SubmitButton>
			<Button
				variant="link"
				class="w-full"
				onclick={() => {
					needsCode = false;
					form.values.code = '';
				}}>{m.common_back()}</Button
			>
		{:else}
			<Field.Group>
				<Field.Field data-invalid={!!form.errors.email}>
					<Field.Label for="email">{m.auth_email()}</Field.Label>
					<Input
						id="email"
						type="email"
						autocomplete="email"
						bind:value={form.values.email}
						aria-invalid={!!form.errors.email}
						required
					/>
					<Field.Error errors={form.fieldErrors('email')} />
				</Field.Field>
				<Field.Field data-invalid={!!form.errors.password}>
					<Field.Label for="password">{m.auth_password()}</Field.Label>
					<PasswordInput
						id="password"
						autocomplete="current-password"
						bind:value={form.values.password}
						aria-invalid={!!form.errors.password}
						required
					/>
					<Field.Error errors={form.fieldErrors('password')} />
				</Field.Field>
			</Field.Group>
			<SubmitButton class="w-full" busy={form.submitting}>{m.auth_login_submit()}</SubmitButton>
		{/if}
	</form>
</AuthCard>
