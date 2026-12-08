import CalendarDays from '@lucide/svelte/icons/calendar-days';
import Settings from '@lucide/svelte/icons/settings';
import Users from '@lucide/svelte/icons/users';
import { m } from '$lib/paraglide/messages';

export interface NavItem {
	href: string;
	/** A function so the label is translated at render time. */
	label: () => string;
	icon: typeof CalendarDays;
	/** Match only this exact path (for section roots). */
	exact?: boolean;
}

export interface NavGroup {
	label: () => string;
	items: NavItem[];
}

/** The sidebar. Add an entry here when you add a page. */
export const NAVIGATION: NavGroup[] = [
	{
		label: m.nav_cabinet,
		items: [
			{ href: '/agenda', label: m.nav_agenda, icon: CalendarDays },
			{ href: '/patients', label: m.nav_patients, icon: Users },
			{ href: '/settings', label: m.settings_title, icon: Settings },
		],
	},
];
