<script lang="ts">
	let { children } = $props();
</script>

<div class="min-h-svh bg-muted print:bg-white">
	{@render children()}
</div>
