import FileClock from '@lucide/svelte/icons/file-clock';
import LayoutDashboard from '@lucide/svelte/icons/layout-dashboard';
import SlidersHorizontal from '@lucide/svelte/icons/sliders-horizontal';
import Users from '@lucide/svelte/icons/users';
import { m } from '$lib/paraglide/messages';

export interface NavItem {
	href: string;
	/** A function so the label is translated at render time. */
	label: () => string;
	icon: typeof LayoutDashboard;
	/** Match only this exact path (for section roots like /admin). */
	exact?: boolean;
}

export interface NavGroup {
	label: () => string;
	items: NavItem[];
	adminOnly?: boolean;
}

/** The sidebar. Add an entry here when you add a page. */
export const NAVIGATION: NavGroup[] = [
	{
		label: m.nav_workspace,
		items: [
			{ href: '/dashboard', label: m.nav_dashboard, icon: LayoutDashboard },
			{ href: '/patients', label: m.nav_patients, icon: Users },
		],
	},
	{
		label: m.nav_administration,
		adminOnly: true,
		items: [
			{ href: '/admin/settings', label: m.nav_admin_settings, icon: SlidersHorizontal },
			{ href: '/admin/audit', label: m.nav_admin_audit, icon: FileClock },
		],
	},
];
