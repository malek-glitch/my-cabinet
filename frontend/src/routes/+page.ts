import { redirect } from '@sveltejs/kit';

// No public landing page: the cabinet app starts at the dashboard (the (app) guard sends
// signed-out visitors to /login).
export const load = () => {
	redirect(307, '/dashboard');
};
