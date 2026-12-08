import { expect, test } from '@playwright/test';
import { signIn } from './support';

async function newSession(page: import('@playwright/test').Page, name: string) {
	await page.goto('/patients/new');
	await page.getByLabel('Nom', { exact: true }).fill(name);
	await page.getByLabel('Prénom').fill('Test');
	await page.getByRole('button', { name: 'Créer' }).click();
	await page.getByRole('link', { name: 'Nouvelle séance' }).click();
}

test('shortcuts, suggestions and kits fill the session in a few keystrokes', async ({ page }) => {
	await signIn(page);
	await newSession(page, `Raccourci${Date.now().toString(36)}`);

	// Act shortcut + Tab expands, and moves on to the next row.
	await page.getByLabel('Dents, ligne 1').fill('16');
	await page.getByLabel('Acte, ligne 1').fill('det');
	await expect(page.getByRole('option', { name: /Détartrage/ }).first()).toBeVisible();
	await page.getByLabel('Acte, ligne 1').press('Tab');
	await expect(page.getByLabel('Acte, ligne 1')).toHaveValue('Détartrage');
	await expect(page.getByLabel('Dents, ligne 2')).toBeFocused();

	// Typing part of a label (accents ignored) + Enter picks the suggestion.
	await page.getByLabel('Acte, ligne 2').fill('obturation comp');
	await page.getByLabel('Acte, ligne 2').press('Enter');
	await expect(page.getByLabel('Acte, ligne 2')).toHaveValue('Obturation composite');

	// Free text that matches nothing strongly stays as typed.
	await page.getByLabel('Acte, ligne 3').fill('Conseils hygiène');
	await page.getByLabel('Acte, ligne 3').press('Enter');
	await expect(page.getByLabel('Acte, ligne 3')).toHaveValue('Conseils hygiène');

	// A medicine brings its usual dosage and duration, selected for a quick change.
	await page.getByLabel('Ordonnance').click();
	await page.keyboard.type('amox');
	await page.keyboard.press('Enter');
	await expect(page.getByLabel('Médicament, ligne 1')).toHaveValue('Amoxicilline 1 g');
	await expect(page.getByLabel('Posologie, ligne 1')).toHaveValue('1 comprimé matin et soir');
	await expect(page.getByLabel('Durée, ligne 1')).toHaveValue('6 jours');
	await expect(page.getByLabel('Posologie, ligne 1')).toBeFocused();

	// A kit shortcut fills several rows.
	await page.getByRole('button', { name: 'Ajouter un médicament' }).click();
	await page.keyboard.type('postext');
	await page.keyboard.press('Tab');
	await expect(page.getByLabel('Médicament, ligne 2')).toHaveValue('Amoxicilline 1 g');
	await expect(page.getByLabel('Médicament, ligne 3')).toHaveValue('Paracétamol 1 g');
	await expect(page.getByLabel('Médicament, ligne 4')).toHaveValue(/Chlorhexidine/);

	await page.keyboard.press('ControlOrMeta+s');
	await expect(page.getByText('Séance enregistrée.')).toBeVisible();
	await expect(page.getByText('Conseils hygiène')).toBeVisible();
	await expect(page.getByText('4 médicaments')).toBeVisible();
});

test('add your own shortcut in the catalog and use it', async ({ page }) => {
	const shortcut = `gv${Date.now().toString(36).slice(-4)}`;
	const label = `Gouttière ${shortcut}`;
	await signIn(page);
	await page.goto('/settings/catalog');
	await page.getByRole('button', { name: 'Ajouter' }).click();
	await page.getByRole('dialog').getByLabel('Acte').fill(label);
	await page.getByRole('dialog').getByLabel('Raccourci').fill(shortcut);
	await page.getByRole('dialog').getByRole('button', { name: 'Enregistrer' }).click();
	await expect(page.getByRole('cell', { name: label })).toBeVisible();

	await newSession(page, `Catalogue${Date.now().toString(36)}`);
	await page.getByLabel('Acte, ligne 1').fill(shortcut);
	await page.getByLabel('Acte, ligne 1').press('Tab');
	await expect(page.getByLabel('Acte, ligne 1')).toHaveValue(label);
});
