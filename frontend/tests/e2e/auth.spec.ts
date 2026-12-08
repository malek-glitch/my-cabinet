import { expect, test } from '@playwright/test';
import { ADMIN_EMAIL, open, signIn } from './support';

test('sign in and sign out', async ({ page }) => {
	await signIn(page);
	await page.getByRole('button', { name: new RegExp(ADMIN_EMAIL) }).click();
	await page.getByRole('menuitem', { name: 'Se déconnecter' }).click();
	await expect(page).toHaveURL(/\/login/);
});

test('a wrong password shows an error', async ({ page }) => {
	await open(page, '/login');
	await page.getByLabel('E-mail').fill(ADMIN_EMAIL);
	await page.getByLabel('Mot de passe', { exact: true }).fill('not-the-password');
	await page.getByRole('button', { name: 'Se connecter' }).click();
	await expect(page.getByText('E-mail ou mot de passe incorrect.')).toBeVisible();
});

test('a guest is sent to the login page', async ({ page }) => {
	await page.goto('/dashboard');
	await expect(page).toHaveURL(/\/login\?redirect=%2Fdashboard/);
});

test('there is no public sign-up page', async ({ page }) => {
	const response = await page.goto('/register');
	expect(response?.status()).toBe(404);
});
