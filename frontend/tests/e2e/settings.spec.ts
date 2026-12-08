import { expect, test } from '@playwright/test';
import { signIn } from './support';

test('settings hold the activity log and the idle lock; no administration menu', async ({ page }) => {
	await signIn(page);
	await expect(page.getByRole('link', { name: "Journal d'audit" })).toHaveCount(0);

	await page.getByRole('link', { name: 'Paramètres' }).first().click();
	await page.getByRole('link', { name: "Journal d'activité" }).click();
	await expect(page).toHaveURL(/\/settings\/activity$/);
	await expect(page.getByRole('cell', { name: 'Connexion', exact: true }).first()).toBeVisible();

	await page.getByRole('link', { name: 'Sécurité' }).click();
	const lock = page.getByRole('radiogroup', { name: 'Verrouillage automatique' });
	const initial = await lock.getByRole('radio', { checked: true }).innerText();
	try {
		await lock.getByRole('radio', { name: '30 min' }).click();
		await expect(lock.getByRole('radio', { name: '30 min' })).toBeChecked();
		await page.goto('/settings/activity?action=admin.');
		await expect(page.getByText(/Verrouillage automatique : \d+ → 30/).first()).toBeVisible();
	} finally {
		await page.goto('/settings/security');
		await lock.getByRole('radio', { name: initial }).click();
		await expect(lock.getByRole('radio', { name: initial })).toBeChecked();
	}
});
