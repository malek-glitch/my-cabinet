<script lang="ts">
	import { toast } from 'svelte-sonner';
	import { z } from 'zod';
	import { api, call } from '$lib/api/client';
	import { session } from '$lib/auth/session.svelte';
	import FormAlert from '$lib/components/app/FormAlert.svelte';
	import Seo from '$lib/components/app/Seo.svelte';
	import SubmitButton from '$lib/components/app/SubmitButton.svelte';
	import * as Card from '$lib/components/ui/card';
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { createForm } from '$lib/forms/form.svelte';
	import { required } from '$lib/forms/schemas';
	import { m } from '$lib/paraglide/messages';

	const user = $derived(session.user!);

	const form = createForm({
		schema: z.object({ fullName: required(100) }),
		initial: { fullName: session.user!.fullName },
		onSubmit: async (values) => {
			session.user = await call(api.PATCH('/api/v1/me', { body: values }));
			toast.success(m.profile_saved());
		},
	});
</script>

<Seo title={m.profile_title()} />

<Card.Root>
	<Card.Header>
		<Card.Title>{m.profile_title()}</Card.Title>
		<Card.Description>{m.profile_subtitle()}</Card.Description>
	</Card.Header>
	<Card.Content>
		<form onsubmit={form.submit} novalidate class="space-y-6">
			<FormAlert message={form.formError} />
			<Field.Group>
				<Field.Field data-invalid={!!form.errors.fullName}>
					<Field.Label for="fullName">{m.profile_name()}</Field.Label>
					<Input
						id="fullName"
						autocomplete="name"
						bind:value={form.values.fullName}
						aria-invalid={!!form.errors.fullName}
					/>
					<Field.Error errors={form.fieldErrors('fullName')} />
				</Field.Field>
				<Field.Field>
					<Field.Label for="email">{m.profile_email()}</Field.Label>
					<Input id="email" value={user.email} readonly disabled dir="ltr" class="text-start" />
					<Field.Description>{m.profile_email_hint()}</Field.Description>
				</Field.Field>
			</Field.Group>
			<div class="flex justify-end">
				<SubmitButton busy={form.submitting}>{m.common_save()}</SubmitButton>
			</div>
		</form>
	</Card.Content>
</Card.Root>
