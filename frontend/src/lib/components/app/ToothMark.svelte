<script lang="ts">
	/** The app's mark: a tooth with a shine. Takes the text colour; the shine uses `--tooth-shine`. */
	let { class: className }: { class?: string } = $props();
</script>

<svg viewBox="0 0 64 64" class={className} aria-hidden="true">
	<path
		d="M32 15.5C27.2 10.6 19.6 9.6 14.6 13.4 8.6 18 9 27.4 11.8 34.2c2 4.9 3 11.4 5 17.4 1.3 4 5.4 4.7 7.1.6 1.9-4.6 3.1-10.4 8.1-10.4s6.2 5.8 8.1 10.4c1.7 4.1 5.8 3.4 7.1-.6 2-6 3-12.5 5-17.4 2.8-6.8 3.2-16.2-2.8-20.8-5-3.8-12.6-2.8-17.4 2.1Z"
		fill="currentColor"
	/>
	<path
		d="M18.5 22.5c.6-3.6 3.8-5.6 7.6-4.6"
		fill="none"
		stroke="var(--tooth-shine, var(--primary))"
		stroke-width="3.6"
		stroke-linecap="round"
	/>
</svg>
