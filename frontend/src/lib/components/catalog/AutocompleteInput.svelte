<script lang="ts" module>
	export interface Suggestion {
		id: string;
		label: string;
		shortcut?: string | null;
		/** A second line: default dosage, kit contents… */
		detail?: string;
		/** Shown as a small tag (e.g. "Kit"). */
		tag?: string;
	}
</script>

<script lang="ts">
	import type { HTMLInputAttributes } from 'svelte/elements';
	import { fold } from '$lib/catalog/match';
	import { Input } from '$lib/components/ui/input';
	import { cn } from '$lib/utils';

	let {
		value = $bindable(''),
		suggest,
		onpick,
		onkeydown,
		oninput,
		class: className,
		...rest
	}: Omit<HTMLInputAttributes, 'value' | 'type' | 'files'> & {
		value?: string;
		/** Ranked suggestions for what's typed (computed locally, so it can run on every keystroke). */
		suggest: (query: string) => Suggestion[];
		/** The caller fills the field(s) and moves focus. */
		onpick: (suggestion: Suggestion) => void;
	} = $props();

	const listId = $props.id();

	/** Open only after typing, so tabbing through filled fields doesn't pop lists up. */
	let typed = $state(false);
	let focused = $state(false);

	const suggestions = $derived(typed && focused ? suggest(value) : []);
	const open = $derived(suggestions.length > 0);

	/**
	 * The top suggestion is pre-selected only when it clearly is what's being typed (its shortcut,
	 * or the start of its label): otherwise Enter keeps the free text the dentist wrote.
	 */
	function strongMatch(suggestion: Suggestion | undefined): boolean {
		if (!suggestion) return false;
		const query = fold(value);
		return (!!suggestion.shortcut && fold(suggestion.shortcut) === query) || fold(suggestion.label).startsWith(query);
	}

	/** Highlighted row: reset on every new list, moved by the arrow keys. */
	let active = $derived(strongMatch(suggestions[0]) ? 0 : -1);

	function pick(suggestion: Suggestion) {
		typed = false;
		active = -1;
		onpick(suggestion);
	}

	function handleKeydown(event: KeyboardEvent & { currentTarget: EventTarget & HTMLInputElement }) {
		if (open && !event.isComposing) {
			if (event.key === 'ArrowDown') {
				event.preventDefault();
				active = (active + 1) % suggestions.length;
			} else if (event.key === 'ArrowUp') {
				event.preventDefault();
				active = active <= 0 ? suggestions.length - 1 : active - 1;
			} else if ((event.key === 'Enter' || event.key === 'Tab') && active >= 0) {
				// Tab only accepts what was picked with the arrows or an exact shortcut.
				if (event.key === 'Enter' || strongMatch(suggestions[active])) {
					event.preventDefault();
					pick(suggestions[active]);
					return;
				}
			} else if (event.key === 'Escape') {
				event.preventDefault();
				event.stopPropagation();
				typed = false;
				return;
			}
		}
		onkeydown?.(event);
	}
</script>

<div class="relative">
	<Input
		{...rest}
		bind:value
		type="text"
		class={className}
		role="combobox"
		autocomplete="off"
		aria-autocomplete="list"
		aria-expanded={open}
		aria-controls={listId}
		aria-activedescendant={open && active >= 0 ? `${listId}-${active}` : undefined}
		oninput={(event) => {
			typed = true;
			oninput?.(event);
		}}
		onfocus={() => (focused = true)}
		onblur={() => {
			focused = false;
			typed = false;
		}}
		onkeydown={handleKeydown}
	/>
	{#if open}
		<ul
			id={listId}
			role="listbox"
			class="absolute inset-x-0 top-full z-50 mt-1 max-h-72 overflow-auto rounded-md border bg-popover p-1 text-popover-foreground shadow-md"
		>
			{#each suggestions as suggestion, index (suggestion.id)}
				<li
					id="{listId}-{index}"
					role="option"
					aria-selected={index === active}
					class={cn(
						'flex cursor-pointer items-start gap-2 rounded-sm px-2 py-1.5 text-sm',
						index === active && 'bg-accent text-accent-foreground',
					)}
					onmousedown={(event) => {
						// Keep the focus in the input; pick on mousedown, before blur closes the list.
						event.preventDefault();
						pick(suggestion);
					}}
					onmouseenter={() => (active = index)}
				>
					<div class="min-w-0 flex-1">
						<p class="truncate">
							{suggestion.label}
							{#if suggestion.tag}
								<span
									class="ms-1 rounded bg-primary/15 px-1 py-0.5 text-[10px] font-medium text-primary-strong uppercase"
									>{suggestion.tag}</span
								>
							{/if}
						</p>
						{#if suggestion.detail}<p class="truncate text-xs text-muted-foreground">{suggestion.detail}</p>{/if}
					</div>
					{#if suggestion.shortcut}
						<kbd class="shrink-0 rounded border bg-muted px-1.5 font-mono text-[11px] text-muted-foreground"
							>{suggestion.shortcut}</kbd
						>
					{/if}
				</li>
			{/each}
		</ul>
	{/if}
</div>
