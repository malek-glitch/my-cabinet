import { expect, test, type Page } from '@playwright/test';
import { signIn } from './support';

const SHOTS = process.env.E2E_SCREENSHOTS;

async function createPatient(page: Page, name: string) {
	await page.goto('/patients/new');
	await page.getByLabel('Nom', { exact: true }).fill(name);
	await page.getByLabel('Prénom').fill('Rdv');
	await page.getByRole('button', { name: 'Créer' }).click();
	await expect(page.getByRole('heading', { name: new RegExp(name, 'i') })).toBeVisible();
}

/** A day of its own in the future, so runs never collide. */
function futureDay(offset: number) {
	const date = new Date();
	date.setDate(date.getDate() + 400 + offset);
	return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function nextDay(iso: string) {
	const [y, m, d] = iso.split('-').map(Number);
	const date = new Date(y, m - 1, d + 1);
	return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

test('book from the agenda, start the session from the appointment, see it done', async ({ page }) => {
	const name = `Agenda${Date.now().toString(36)}`;
	const day = futureDay(Math.floor(Math.random() * 300));
	await signIn(page);
	await createPatient(page, name);

	await page.goto(`/agenda?date=${day}`);
	await expect(page.getByText('Aucun rendez-vous ce jour-là.')).toBeVisible();
	await page.getByRole('button', { name: 'Nouveau rendez-vous' }).first().click();
	const dialog = page.getByRole('dialog');
	await dialog.getByLabel('Patient').fill(name.toLowerCase());
	await dialog.getByRole('option', { name: new RegExp(name, 'i') }).click();
	await dialog.getByLabel('Heure').fill('10:30');
	await dialog.getByRole('button', { name: '45 min' }).click();
	await dialog.getByLabel('Motif').fill('Détartrage');
	await dialog.getByRole('button', { name: 'Enregistrer' }).click();

	await expect(page.getByText('10:30')).toBeVisible();
	await expect(page.getByText('11:15')).toBeVisible();
	await expect(page.getByText('1 rendez-vous à venir')).toBeVisible();
	await page.getByRole('button', { name: 'Actions' }).click();
	await page.getByRole('menuitem', { name: 'Déplacer ou modifier' }).click();
	await expect(page.getByRole('dialog').getByText('Modifier le rendez-vous')).toBeVisible();
	await page.getByRole('dialog').getByRole('button', { name: 'Annuler' }).click();
	if (SHOTS) await page.screenshot({ path: `${SHOTS}/agenda-day.png` });

	await page.getByRole('link', { name: 'Commencer la séance' }).click();
	await expect(page).toHaveURL(/\/visits\/new\?appointment=/);
	await page.getByLabel('Acte, ligne 1').fill('Détartrage');
	await page.keyboard.press('ControlOrMeta+s');
	await expect(page.getByText('Séance enregistrée.')).toBeVisible();

	await page.goto(`/agenda?date=${day}`);
	await expect(page.getByText('Séance faite')).toBeVisible();
	await expect(page.getByRole('link', { name: 'Voir la séance' })).toBeVisible();

	// Menu actions open their dialogs.
	await page.getByRole('button', { name: 'Actions' }).click();
	await page.getByRole('menuitem', { name: 'Ouvrir le dossier' }).click();
	await expect(page).toHaveURL(/\/patients\//);
	await page.goBack();
	await expect(page.getByText('Séance faite')).toBeVisible();
	await page.getByRole('heading', { level: 1 }).click();

	// Keyboard: → goes to the next day.
	await page.keyboard.press('ArrowRight');
	await expect(page).toHaveURL(new RegExp(`date=${nextDay(day)}`));
});

test('book from the patient file and find it in the week view', async ({ page }) => {
	const name = `Semaine${Date.now().toString(36)}`;
	const day = futureDay(320 + Math.floor(Math.random() * 300));
	await signIn(page);
	await createPatient(page, name);

	await page.getByRole('button', { name: 'Prendre RDV' }).first().click();
	const dialog = page.getByRole('dialog');
	await expect(dialog.getByText(new RegExp(name, 'i'))).toBeVisible();
	await dialog.getByLabel('Date').fill(day);
	await dialog.getByLabel('Heure').fill('16:00');
	await dialog.getByRole('button', { name: 'Enregistrer' }).click();
	await expect(page.getByText('Rendez-vous enregistré.')).toBeVisible();
	await expect(page.getByText('· 16:00')).toBeVisible();

	await page.goto(`/agenda?date=${day}&view=week`);
	await expect(page.getByRole('button', { name: new RegExp(`16:00.*${name}`, 'i') })).toBeVisible();
	if (SHOTS) await page.screenshot({ path: `${SHOTS}/agenda-week.png` });
});
