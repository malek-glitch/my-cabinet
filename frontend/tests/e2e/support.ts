import { expect, type Page } from '@playwright/test';

export const ADMIN_EMAIL = process.env.E2E_ADMIN_EMAIL ?? 'admin@my-cabinet.local';
export const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD ?? 'change-me-admin-password';

/** Opens a page and waits until it is interactive (server-rendered pages hydrate first). */
export async function open(page: Page, path: string) {
	await page.goto(path);
	await expect(page.locator('html[data-hydrated]')).toBeAttached();
}

export async function signIn(page: Page, email = ADMIN_EMAIL, password = ADMIN_PASSWORD) {
	await open(page, '/login');
	await page.getByLabel('E-mail').fill(email);
	await page.getByLabel('Mot de passe', { exact: true }).fill(password);
	await page.getByRole('button', { name: 'Se connecter' }).click();
	await expect(page).toHaveURL(/\/dashboard$/);
}
