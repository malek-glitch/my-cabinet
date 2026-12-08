<script lang="ts">
	import * as Field from '$lib/components/ui/field';
	import { Input } from '$lib/components/ui/input';
	import { Textarea } from '$lib/components/ui/textarea';
	import type { Form } from '$lib/forms/form.svelte';
	import { toIsoDate } from '$lib/i18n/format';
	import { m } from '$lib/paraglide/messages';
	import type { PatientForm } from './schema';

	let {
		form,
		idPrefix = 'patient',
		autofocus = false,
	}: { form: Form<PatientForm>; idPrefix?: string; autofocus?: boolean } = $props();

	const id = (name: string) => `${idPrefix}-${name}`;
	const today = toIsoDate(new Date());
</script>

<Field.Group>
	<div class="grid gap-4 sm:grid-cols-2">
		<Field.Field data-invalid={!!form.errors.lastName}>
			<Field.Label for={id('lastName')}>{m.patients_field_last_name()}</Field.Label>
			<Input
				id={id('lastName')}
				bind:value={form.values.lastName}
				aria-invalid={!!form.errors.lastName}
				autocomplete="off"
				{autofocus}
			/>
			<Field.Error errors={form.fieldErrors('lastName')} />
		</Field.Field>
		<Field.Field data-invalid={!!form.errors.firstName}>
			<Field.Label for={id('firstName')}>{m.patients_field_first_name()}</Field.Label>
			<Input
				id={id('firstName')}
				bind:value={form.values.firstName}
				aria-invalid={!!form.errors.firstName}
				autocomplete="off"
			/>
			<Field.Error errors={form.fieldErrors('firstName')} />
		</Field.Field>
		<Field.Field data-invalid={!!form.errors.birthDate}>
			<Field.Label for={id('birthDate')}>
				{m.patients_field_birth_date()}
				<span class="font-normal text-muted-foreground">({m.common_optional()})</span>
			</Field.Label>
			<Input
				id={id('birthDate')}
				type="date"
				max={today}
				bind:value={form.values.birthDate}
				aria-invalid={!!form.errors.birthDate}
			/>
			<Field.Error errors={form.fieldErrors('birthDate')} />
		</Field.Field>
		<Field.Field data-invalid={!!form.errors.phone}>
			<Field.Label for={id('phone')}>
				{m.patients_field_phone()}
				<span class="font-normal text-muted-foreground">({m.common_optional()})</span>
			</Field.Label>
			<Input
				id={id('phone')}
				type="tel"
				dir="ltr"
				class="text-start"
				bind:value={form.values.phone}
				aria-invalid={!!form.errors.phone}
				autocomplete="off"
			/>
			<Field.Error errors={form.fieldErrors('phone')} />
		</Field.Field>
	</div>
	<Field.Field data-invalid={!!form.errors.observations}>
		<Field.Label for={id('observations')}>
			{m.patients_field_observations()}
			<span class="font-normal text-muted-foreground">({m.common_optional()})</span>
		</Field.Label>
		<Textarea
			id={id('observations')}
			rows={4}
			bind:value={form.values.observations}
			aria-invalid={!!form.errors.observations}
			aria-describedby={id('observations-hint')}
		/>
		<Field.Description id={id('observations-hint')}>{m.patients_observations_hint()}</Field.Description>
		<Field.Error errors={form.fieldErrors('observations')} />
	</Field.Field>
</Field.Group>
