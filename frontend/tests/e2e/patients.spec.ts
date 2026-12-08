import { expect, test } from '@playwright/test';
import { signIn } from './support';

test('create, find, edit and archive a patient from the keyboard', async ({ page }) => {
	const family = `Trabelsi${Date.now().toString(36)}`;
	await signIn(page);

	// "n" anywhere opens a new patient file.
	await page.keyboard.press('n');
	await expect(page).toHaveURL(/\/patients\/new$/);
	await page.getByLabel('Nom', { exact: true }).fill(family);
	await page.getByLabel('Prénom').fill('Hélène');
	await page.getByLabel(/Date de naissance/).fill('1990-04-12');
	await page.getByLabel(/Téléphone/).fill('+216 98 123 456');
	await page.getByLabel(/Observations/).fill('Allergie à la pénicilline');
	await page.getByRole('button', { name: 'Créer' }).click();

	await expect(page.getByRole('heading', { name: `${family.toUpperCase()} Hélène` })).toBeVisible();
	await expect(page.getByText('Allergie à la pénicilline')).toBeVisible();

	// "/" jumps to the search; accents and case don't matter; arrows + Enter open the result.
	await page.keyboard.press('/');
	await expect(page).toHaveURL(/\/patients$/);
	await page.locator('#patient-search').fill(`helene ${family.toLowerCase()}`);
	await expect(page.locator('#patient-results li')).toHaveCount(1);
	await page.locator('#patient-search').press('Enter');
	await expect(page.getByRole('heading', { name: `${family.toUpperCase()} Hélène` })).toBeVisible();

	// Observations sit right under the name.
	await expect(page.getByRole('note', { name: 'À savoir avant de soigner' })).toContainText('pénicilline');

	// "e" edits the file.
	await page.keyboard.press('e');
	await page
		.getByRole('dialog')
		.getByLabel(/Téléphone/)
		.fill('98 000 111');
	await page.getByRole('dialog').getByRole('button', { name: 'Enregistrer' }).click();
	await expect(page.getByText('98 000 111')).toBeVisible();

	// Search by birth date: typed in the search box, or with the date filter.
	await page.goto('/patients');
	await page.locator('#patient-search').fill(`12/04/1990 ${family}`);
	await expect(page.locator('#patient-results li')).toHaveCount(1);
	await page.locator('#patient-search').fill(family);
	await page.getByLabel('Né(e) le').fill('1990-04-13');
	await expect(page.getByText('Aucun patient ne correspond')).toBeVisible();
	await page.getByLabel('Né(e) le').fill('1990-04-12');
	await expect(page.locator('#patient-results li')).toHaveCount(1);
	await page.locator('#patient-results a').first().click();

	// Archive from the actions menu.
	await page.getByRole('button', { name: 'Actions' }).click();
	await page.getByRole('menuitem', { name: 'Archiver' }).click();
	await page.getByRole('alertdialog').getByRole('button', { name: 'Archiver' }).click();
	await expect(page.getByText('Ce patient est archivé')).toBeVisible();

	await page.goto(`/patients?q=${family}`);
	await expect(page.getByText(`Aucun patient ne correspond`)).toBeVisible();
});
