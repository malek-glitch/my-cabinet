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

	// Interventions: one act per line; the cursor starts there, Enter goes to the next line.
	await expect(page.getByLabel('Acte, ligne 1')).toBeFocused();
	await expect(page.getByLabel(/^Dents/)).toHaveCount(0);
	await page.keyboard.type('Traitement canalaire');
	await page.keyboard.press('Enter');
	await expect(page.getByLabel('Acte, ligne 2')).toBeFocused();
	await page.keyboard.type('Pansement');
	// Backspace on an emptied line goes back up; a frequent act is one click.
	await page.keyboard.press('ControlOrMeta+a');
	await page.keyboard.press('Backspace');
	await page.keyboard.press('Backspace');
	await expect(page.getByLabel('Acte, ligne 1')).toBeFocused();
	const frequent = page.getByRole('group', { name: 'Fréquents' }).getByRole('button').first();
	const picked = await frequent.innerText();
	await frequent.click();
	await expect(page.getByLabel('Acte, ligne 2')).toHaveValue(picked);
	await expect(page.getByLabel('Acte, ligne 3')).toBeFocused();

	await page.getByRole('button', { name: /Ajouter une ordonnance/ }).click();
	await expect(page.getByLabel('Médicament, ligne 1')).toBeFocused();
	await page.keyboard.type('Amoxicilline 1 g');
	await page.keyboard.press('Enter');
	await page.keyboard.type('1 cp × 2/j');
	await page.keyboard.press('Enter');
	await page.keyboard.type('6 jours');
	await page.keyboard.press('Enter');
	await page.keyboard.type('Paracétamol 1 g');

	await page.getByRole('button', { name: /Prévoir le prochain rendez-vous/ }).click();
	await page.getByRole('button', { name: 'Dans 2 semaines' }).click();
	await expect(page.getByRole('button', { name: 'Dans 2 semaines' })).toHaveAttribute('aria-pressed', 'true');
	await expect(page.getByRole('button', { name: 'Dans 1 semaine' })).toHaveAttribute('aria-pressed', 'false');
	await page.getByLabel('Motif').fill('Obturation');
	await shot(page, 'visit-editor');

	await page.keyboard.press('ControlOrMeta+p');
	await expect(page).toHaveURL(/\/print\/prescription\//);
	// Nothing but the prescription on the print page: no "saved" toast.
	await expect(page.getByText('Séance enregistrée.')).toHaveCount(0);
	await expect(page.getByText('Amoxicilline 1 g')).toBeVisible();
	await expect(page.getByText('1 cp × 2/j — 6 jours')).toBeVisible();
	await expect(page.getByText(`${family.toUpperCase()} Amel`)).toBeVisible();
	await expect.poll(() => page.evaluate(() => (window as unknown as { printed: number }).printed)).toBe(1);
	await shot(page, 'print-view');

	await page.getByRole('link', { name: 'Retour' }).click();
	await expect(page.getByText('Traitement canalaire')).toBeVisible();
	await expect(page.getByText(picked).first()).toBeVisible();
	await expect(page.getByText('2 médicaments')).toBeVisible();
	await expect(page.getByText(/Prochain RDV/)).toBeVisible();
	await expect(page.getByText(/Imprimée le/)).toBeVisible();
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
