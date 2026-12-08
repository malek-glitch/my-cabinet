import { createHmac } from 'node:crypto';
import { expect, test } from '@playwright/test';
import { ADMIN_EMAIL, ADMIN_PASSWORD, open, signIn } from './support';

/** RFC 6238 code for a base32 secret, `offset` steps from now. */
function totp(secret: string, offset = 0): string {
	const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
	let bits = '';
	for (const char of secret.replace(/\s/g, '')) bits += alphabet.indexOf(char).toString(2).padStart(5, '0');
	const key = Buffer.from(bits.match(/.{8}/g)!.map((byte) => parseInt(byte, 2)));
	const counter = Buffer.alloc(8);
	counter.writeBigUInt64BE(BigInt(Math.floor(Date.now() / 30_000) + offset));
	const hash = createHmac('sha1', key).update(counter).digest();
	const at = hash[hash.length - 1] & 0x0f;
	return String((hash.readUInt32BE(at) & 0x7fffffff) % 1_000_000).padStart(6, '0');
}

test('the screen locks, survives a reload, and unlocks with the password', async ({ page }) => {
	await signIn(page);
	await page.getByRole('button', { name: new RegExp(ADMIN_EMAIL) }).click();
	await page.getByRole('menuitem', { name: "Verrouiller l'écran" }).click();
	await expect(page.getByRole('heading', { name: 'Session verrouillée' })).toBeVisible();

	await page.reload();
	await expect(page.getByRole('heading', { name: 'Session verrouillée' })).toBeVisible();
	// Shortcuts don't reach the app behind the lock.
	await page.keyboard.press('n');
	await expect(page).toHaveURL(/\/agenda/);

	await page.getByLabel('Mot de passe', { exact: true }).fill('not-the-password');
	await page.getByRole('button', { name: 'Déverrouiller' }).click();
	await expect(page.getByText(/incorrect/i)).toBeVisible();
	await page.getByLabel('Mot de passe', { exact: true }).fill(ADMIN_PASSWORD);
	await page.getByRole('button', { name: 'Déverrouiller' }).click();
	await expect(page.getByRole('heading', { name: 'Session verrouillée' })).toBeHidden();
});

test('two-factor sign-in: enable it, sign in with a code, turn it off', async ({ page, request }) => {
	await signIn(page);
	// Kept to turn 2FA off at the end with the password alone, whatever happens in between.
	const token = await page.evaluate(() => {
		for (const key of Object.keys(localStorage)) {
			const value = JSON.parse(localStorage.getItem(key) ?? 'null');
			if (value?.accessToken) return value.accessToken as string;
		}
		return null;
	});
	expect(token).toBeTruthy();

	await page.goto('/settings/security');
	await page.getByRole('button', { name: 'Activer' }).click();
	const secret = (await page.locator('code').innerText()).replace(/\s/g, '');
	await expect(page.getByRole('img', { name: /QR code/ })).toBeVisible();

	try {
		await page.getByLabel('Code de vérification').fill(totp(secret));
		await page.getByLabel('Mot de passe', { exact: true }).fill(ADMIN_PASSWORD);
		await page.getByRole('button', { name: 'Activer' }).click();
		await expect(page.getByText('Vérification en deux étapes activée.')).toBeVisible();

		await page.evaluate(() => localStorage.clear());
		await open(page, '/login');
		await page.getByLabel('E-mail').fill(ADMIN_EMAIL);
		await page.getByLabel('Mot de passe', { exact: true }).fill(ADMIN_PASSWORD);
		await page.getByRole('button', { name: 'Se connecter' }).click();
		await expect(page.getByLabel('Code de vérification')).toBeFocused();
		// The enabling code's step is spent: the next step's code (within the drift window) works.
		await page.getByLabel('Code de vérification').fill(totp(secret, 1));
		await page.getByRole('button', { name: 'Vérifier' }).click();
		await expect(page).toHaveURL(/\/agenda/);
	} finally {
		// Always leave the shared test account without 2FA.
		await request.delete('/api/v1/me/totp', {
			headers: { Authorization: `Bearer ${token}` },
			data: { password: ADMIN_PASSWORD },
		});
	}
	const plain = await request.post('/api/v1/auth/login', { data: { email: ADMIN_EMAIL, password: ADMIN_PASSWORD } });
	expect(plain.ok()).toBe(true);
});
