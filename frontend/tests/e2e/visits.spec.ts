import { expect, test, type Page } from '@playwright/test';
import { signIn } from './support';

const SHOTS = process.env.E2E_SCREENSHOTS; // optional folder for screenshots

async function shot(page: Page, name: string) {
	if (SHOTS) await page.screenshot({ path: `${SHOTS}/${name}.png` });
}

test('record a session with a prescription and the next appointment, then print', async ({ page }) => {
	// Headless browsers can't show the print dialog: count the calls instead.
	await page.addInitScript(() => {
		(window as unknown as { printed: number }).printed = 0;
		window.print = () => void (window as unknown as { printed: number }).printed++;
	});
	const family = `Seance${Date.now().toString(36)}`;
	await signIn(page);

	await page.goto('/patients/new');
	await page.getByLabel('Nom', { exact: true }).fill(family);
	await page.getByLabel('Prénom').fill('Amel');
	await page.getByLabel(/Date de naissance/).fill('1985-02-20');
	await page.getByLabel(/Observations/).fill('Diabétique');
	await page.getByRole('button', { name: 'Créer' }).click();
	await page.getByRole('link', { name: 'Nouvelle séance' }).click();

	// Interventions: Enter walks teeth → act → next row.
	await page.getByLabel('Dents, ligne 1').fill('19');
	await page.keyboard.press('Enter');
	await page.keyboard.type('Traitement canalaire');
	await page.keyboard.press('Enter');
	await expect(page.getByLabel('Dents, ligne 2')).toBeFocused();
	await page.keyboard.press('Enter');
	await page.keyboard.type('Détartrage');

	await page.getByLabel('Ordonnance').click();
	await expect(page.getByLabel('Médicament, ligne 1')).toBeFocused();
	await page.keyboard.type('Amoxicilline 1 g');
	await page.keyboard.press('Enter');
	await page.keyboard.type('1 cp × 2/j');
	await page.keyboard.press('Enter');
	await page.keyboard.type('6 jours');
	await page.keyboard.press('Enter');
	await page.keyboard.type('Paracétamol 1 g');

	await page.getByLabel('Prochain rendez-vous').click();
	await page.getByRole('button', { name: 'Dans 2 semaines' }).click();
	await expect(page.getByRole('button', { name: 'Dans 2 semaines' })).toHaveAttribute('aria-pressed', 'true');
	await expect(page.getByRole('button', { name: 'Dans 1 semaine' })).toHaveAttribute('aria-pressed', 'false');
	await page.getByLabel('Motif').fill('Obturation');
	await page.getByLabel('Ordonnance').scrollIntoViewIfNeeded();
	await shot(page, 'visit-editor');

	// 19 isn't a tooth: the row shows the error and nothing is saved.
	await page.keyboard.press('ControlOrMeta+s');
	await expect(page.getByText('Numéros FDI')).toBeVisible();
	await page.getByLabel('Dents, ligne 1').fill('36 37');

	await page.keyboard.press('ControlOrMeta+p');
	await expect(page).toHaveURL(/\/print\/prescription\//);
	await expect(page.getByText('Amoxicilline 1 g')).toBeVisible();
	await expect(page.getByText('1 cp × 2/j — 6 jours')).toBeVisible();
	await expect(page.getByText(`${family.toUpperCase()} Amel`)).toBeVisible();
	await expect.poll(() => page.evaluate(() => (window as unknown as { printed: number }).printed)).toBe(1);
	await shot(page, 'print-view');

	await page.getByRole('link', { name: 'Retour' }).click();
	await expect(page.getByText('Traitement canalaire')).toBeVisible();
	await expect(page.getByText('36, 37')).toBeVisible();
	await expect(page.getByText('2 médicaments')).toBeVisible();
	await expect(page.getByText(/Prochain RDV/)).toBeVisible();
	await expect(page.getByText(/Imprimée le/)).toBeVisible();
	// The teeth chart filters the history by tooth.
	await page.getByRole('button', { name: '36', exact: true }).click();
	await expect(page.getByRole('button', { name: 'Dent 36' })).toBeVisible();
	await shot(page, 'patient-file');
});

test('calibrate the printed layout', async ({ page }) => {
	await signIn(page);
	await page.goto('/settings/print');
	await page.getByLabel('Taille du texte').fill('12');
	await page.getByRole('button', { name: 'Enregistrer' }).click();
	await expect(page.getByText("Réglages d'impression enregistrés.")).toBeVisible();
	await shot(page, 'print-settings');
	await page.getByRole('button', { name: 'Valeurs par défaut' }).click();
	await page.getByRole('button', { name: 'Enregistrer' }).click();
	await expect(page.getByText("Réglages d'impression enregistrés.").first()).toBeVisible();
});
