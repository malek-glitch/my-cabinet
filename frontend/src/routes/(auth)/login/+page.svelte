<script lang="ts">
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import { session } from '$lib/auth/session.svelte';
	import AuthCard from '$lib/components/app/AuthCard.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import PasswordInput from '$lib/components/app/PasswordInput.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { anyPassword, email } from '$lib/forms/schemas';
	import { safeRedirect } from '$lib/navigation';
	import { m } from '$lib/paraglide/messages';

	let { data } = $props();

	const form = createForm({
		schema: z.object({ email: email(), password: anyPassword() }),
		initial: { email: '', password: '' },
		onSubmit: async (values) => {
			session.signIn(await call(api.POST('/api/v1/auth/login', { body: values })));
			await goto(safeRedirect(page.url.searchParams.get('redirect')), { replaceState: true });
		},
	});
</script>

<Seo title={m.auth_login_submit()} />

<AuthCard title={m.auth_login_title({ app: data.config.appName })} description={m.auth_login_subtitle()}>
	<form onsubmit={form.submit} novalidate class="space-y-6">
		<FormAlert message={form.formError} />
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
	</form>
</AuthCard>
