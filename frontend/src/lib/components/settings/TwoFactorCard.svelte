<script lang="ts">
	import ShieldCheck from '@lucide/svelte/icons/shield-check';
	import QRCode from 'qrcode';
	import { toast } from 'svelte-sonner';
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import { errorMessage } from '$lib/api/errors';
	import { session } from '$lib/auth/session.svelte';
	import ConfirmDialog from '$lib/components/app/ConfirmDialog.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import PasswordInput from '$lib/components/app/PasswordInput.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import { Badge } from '$lib/components/ui/badge';
	import { Button } from '$lib/components/ui/button';
	import * as Card from '$lib/components/ui/card';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { anyPassword } from '$lib/forms/schemas';
	import { m } from '$lib/paraglide/messages';

	const enabled = $derived(!!session.user?.totpEnabled);

	/** Set while enabling: the secret to scan. Nothing is saved until a code proves the app has it. */
	let setup = $state<{ secret: string; qr: string } | null>(null);

	async function start() {
		try {
			const { secret, uri } = await call(api.POST('/api/v1/me/totp/setup'));
			// Drawn here, in the browser: the secret never goes to a QR service.
			setup = { secret, qr: await QRCode.toDataURL(uri, { margin: 1, width: 192 }) };
		} catch (error) {
			toast.error(errorMessage(error));
		}
	}

	const enableForm = createForm({
		schema: z.object({
			code: z.string().regex(/^\d{6}$/, { error: () => m.validation_totp() }),
			password: anyPassword(),
		}),
		initial: { code: '', password: '' },
		onSubmit: async (values) => {
			session.user = await call(api.POST('/api/v1/me/totp', { body: { ...values, secret: setup!.secret } }));
			setup = null;
			enableForm.reset();
			toast.success(m.totp_enabled_toast());
		},
	});

	let disabling = $state(false);
	let password = $state('');
	let disableError = $state<string | null>(null);
	async function disable() {
		disableError = null;
		try {
			session.user = await call(api.DELETE('/api/v1/me/totp', { body: { password } }));
		} catch (error) {
			disableError = errorMessage(error);
			throw error;
		}
		toast.success(m.totp_disabled_toast());
	}

	/** "ABCD EFGH …" is easier to type into a phone. */
	const grouped = (secret: string) => secret.match(/.{1,4}/g)?.join(' ') ?? secret;
</script>

<Card.Root>
	<Card.Header>
		<Card.Title class="flex items-center gap-2">
			<ShieldCheck class="size-5" />{m.totp_title()}
			{#if enabled}<Badge variant="secondary">{m.totp_on()}</Badge>{/if}
		</Card.Title>
		<Card.Description>{m.totp_subtitle()}</Card.Description>
	</Card.Header>
	<Card.Content>
		{#if enabled}
			<Button
				variant="outline"
				onclick={() => {
					password = '';
					disableError = null;
					disabling = true;
				}}>{m.totp_disable()}</Button
			>
		{:else if !setup}
			<Button onclick={start}>{m.totp_enable()}</Button>
		{:else}
			<form onsubmit={enableForm.submit} novalidate class="space-y-6">
				<FormAlert message={enableForm.formError} />
				<ol class="list-decimal space-y-4 ps-5 text-sm">
					<li>
						<p>{m.totp_step_scan()}</p>
						<div class="mt-3 flex flex-wrap items-center gap-4">
							<img src={setup.qr} alt={m.totp_qr_alt()} class="size-48 rounded-md border bg-white" />
							<div class="space-y-1">
								<p class="text-xs text-muted-foreground">{m.totp_manual_key()}</p>
								<code class="block rounded bg-muted px-2 py-1 font-mono text-sm select-all" dir="ltr"
									>{grouped(setup.secret)}</code
								>
							</div>
						</div>
					</li>
					<li>
						<p>{m.totp_step_confirm()}</p>
						<div class="mt-3 grid max-w-md gap-4 sm:grid-cols-2">
							<Field.Field data-invalid={!!enableForm.errors.code}>
								<Field.Label for="totp-code">{m.auth_totp_code()}</Field.Label>
								<Input
									id="totp-code"
									inputmode="numeric"
									autocomplete="one-time-code"
									maxlength={6}
									class="font-mono tracking-widest"
									bind:value={enableForm.values.code}
									aria-invalid={!!enableForm.errors.code}
								/>
								<Field.Error errors={enableForm.fieldErrors('code')} />
							</Field.Field>
							<Field.Field data-invalid={!!enableForm.errors.password}>
								<Field.Label for="totp-password">{m.auth_password()}</Field.Label>
								<PasswordInput
									id="totp-password"
									autocomplete="current-password"
									bind:value={enableForm.values.password}
									aria-invalid={!!enableForm.errors.password}
								/>
								<Field.Error errors={enableForm.fieldErrors('password')} />
							</Field.Field>
						</div>
					</li>
				</ol>
				<div class="flex justify-end gap-2">
					<Button type="button" variant="ghost" onclick={() => (setup = null)}>{m.common_cancel()}</Button>
					<SubmitButton busy={enableForm.submitting}>{m.totp_enable()}</SubmitButton>
				</div>
			</form>
		{/if}
	</Card.Content>
</Card.Root>

<ConfirmDialog
	bind:open={disabling}
	title={m.totp_disable_title()}
	description={m.totp_disable_body()}
	confirmLabel={m.totp_disable()}
	confirmDisabled={!password}
	onConfirm={disable}
>
	<Field.Field data-invalid={!!disableError}>
		<Field.Label for="totp-disable-password">{m.auth_password()}</Field.Label>
		<PasswordInput id="totp-disable-password" autocomplete="current-password" bind:value={password} />
		{#if disableError}<Field.Error>{disableError}</Field.Error>{/if}
	</Field.Field>
</ConfirmDialog>
