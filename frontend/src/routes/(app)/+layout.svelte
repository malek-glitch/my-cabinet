<script lang="ts">
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { idleLock } from '$lib/auth/idle-lock.svelte';
	import { session } from '$lib/auth/session.svelte';
	import LockScreen from '$lib/components/app/LockScreen.svelte';
	import AppSidebar from '$lib/components/app/AppSidebar.svelte';
	import ThemeToggle from '$lib/components/app/ThemeToggle.svelte';
	import { Separator } from '$lib/components/ui/separator';
	import * as Sidebar from '$lib/components/ui/sidebar';
	import { SIDEBAR_COOKIE_NAME } from '$lib/components/ui/sidebar/constants';
	import { loginUrl } from '$lib/navigation';
	import { shortcutFor } from '$lib/shortcuts';
	import { m } from '$lib/paraglide/messages';

	let { data, children } = $props();

	// The sidebar remembers whether it was collapsed (a cookie written by the component).
	let sidebarOpen = $state(!document.cookie.split('; ').includes(`${SIDEBAR_COOKIE_NAME}=false`));

	// Signed out here, in another tab, or the session expired: back to the login page.
	$effect(() => {
		if (!session.isAuthenticated) {
			idleLock.clear();
			void goto(loginUrl(page.url), { replaceState: true });
		}
	});

	// Locks the screen after `security.idleLockMinutes` without activity (0 = never).
	$effect(() => {
		const minutes = Number(data.config.settings['security.idleLockMinutes'] ?? 15);
		return idleLock.start(Number.isFinite(minutes) ? minutes : 15);
	});

	async function onKeydown(event: KeyboardEvent) {
		if (idleLock.locked) return;
		const shortcut = shortcutFor(event, !!document.querySelector('[role="dialog"], [role="alertdialog"]'));
		if (!shortcut) return;
		event.preventDefault();
		if (shortcut === 'new-patient') return goto('/patients/new');
		if (page.url.pathname !== '/patients') await goto('/patients');
		document.getElementById('patient-search')?.focus();
	}
</script>

<svelte:window onkeydown={onKeydown} />

<a
	href="#main"
	class="sr-only z-50 rounded-md bg-background px-3 py-2 text-sm font-medium shadow focus:not-sr-only focus:fixed focus:start-4 focus:top-4"
>
	{m.nav_skip()}
</a>

{#if idleLock.locked}<LockScreen />{/if}

<!-- While locked, the app underneath can't be focused or read by assistive technology. -->
<div class="contents" inert={idleLock.locked}>
	<Sidebar.Provider bind:open={sidebarOpen}>
		<AppSidebar appName={data.config.appName} />
		<Sidebar.Inset>
			<header
				class="sticky top-0 z-10 flex h-14 shrink-0 items-center gap-2 border-b bg-background/95 px-4 backdrop-blur"
			>
				<Sidebar.Trigger class="-ms-1" aria-label={m.nav_toggle_sidebar()} />
				<Separator orientation="vertical" class="me-2 data-[orientation=vertical]:h-4" />
				<div class="ms-auto flex items-center gap-1">
					<ThemeToggle />
				</div>
			</header>

			<main id="main" tabindex="-1" class="flex-1 px-4 py-6 outline-none md:px-6 lg:px-8">
				<div class="mx-auto w-full max-w-6xl">
					{@render children()}
				</div>
			</main>
		</Sidebar.Inset>
	</Sidebar.Provider>
</div>
