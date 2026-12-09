#!/usr/bin/env node
/**
 * Fills an EMPTY cabinet with realistic demo data, through the API (so every rule applies):
 * 12 patients, their history over the past year, prescriptions, and an agenda around today.
 * Dates are relative to the day it runs, so the demo always looks current.
 *
 *   DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo-seed.mjs [http://localhost:8080]
 *
 * Without DEMO_EMAIL/DEMO_PASSWORD it reads ADMIN_EMAIL/ADMIN_PASSWORD from ../.env.
 * It refuses to run when the cabinet already has patients: start from a fresh database.
 */
import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE = (process.argv[2] ?? process.env.DEMO_API_URL ?? 'http://localhost:8080').replace(/\/$/, '');

function readEnvFile() {
	const file = join(dirname(fileURLToPath(import.meta.url)), '..', '.env');
	if (!existsSync(file)) return {};
	return Object.fromEntries(
		readFileSync(file, 'utf8')
			.split('\n')
			.filter((line) => /^[A-Z_]+=/.test(line))
			.map((line) => [line.slice(0, line.indexOf('=')), line.slice(line.indexOf('=') + 1).trim()]),
	);
}
const env = readEnvFile();
const EMAIL = process.env.DEMO_EMAIL ?? env.ADMIN_EMAIL;
const PASSWORD = process.env.DEMO_PASSWORD ?? env.ADMIN_PASSWORD;
if (!EMAIL || !PASSWORD) throw new Error('Set DEMO_EMAIL and DEMO_PASSWORD (or ADMIN_* in .env).');

// --- API
let token = '';
async function api(method, path, body) {
	const response = await fetch(BASE + path, {
		method,
		headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
		body: body === undefined ? undefined : JSON.stringify(body),
	});
	const text = await response.text();
	if (!response.ok) throw new Error(`${method} ${path} → ${response.status} ${text}`);
	return text ? JSON.parse(text) : null;
}

// --- Dates, in the machine's local time (the cabinet's). Sundays are skipped: the cabinet is closed.
const pad = (n) => String(n).padStart(2, '0');
const iso = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
/** `offset` days from today (negative = past), moved off Sunday away from today. */
function day(offset) {
	const d = new Date();
	d.setDate(d.getDate() + offset);
	if (offset !== 0 && d.getDay() === 0) d.setDate(d.getDate() + (offset < 0 ? -1 : 1));
	return iso(d);
}
const at = (offset, time) => `${day(offset)}T${time}`;

// --- The demo cabinet
const PATIENTS = [
	{ key: 'amel', lastName: 'Ben Salah', firstName: 'Amel', birthDate: '1985-03-14', phone: '98 214 563', observations: 'Allergie à la pénicilline.' },
	{ key: 'mohamed', lastName: 'Trabelsi', firstName: 'Mohamed', birthDate: '1962-11-02', phone: '22 456 789', observations: 'Diabète de type 2 (metformine). Hypertension artérielle.' },
	{ key: 'sarra', lastName: 'Gharbi', firstName: 'Sarra', birthDate: '1994-07-21', phone: '55 318 902', observations: '' },
	{ key: 'karim', lastName: 'Jebali', firstName: 'Karim', birthDate: '1978-01-30', phone: '97 640 115', observations: "Sous anticoagulant (Sintrom) : contrôler l'INR avant tout acte sanglant." },
	{ key: 'ines', lastName: 'Mejri', firstName: 'Ines', birthDate: '1990-05-09', phone: '29 771 340', observations: 'Enceinte (5e mois) : pas de radiographie, pas d’AINS.' },
	{ key: 'youssef', lastName: 'Hammami', firstName: 'Youssef', birthDate: '2014-09-12', phone: '50 902 447', observations: 'Enfant anxieux : séances courtes. Téléphone de la mère.' },
	{ key: 'leila', lastName: 'Bouazizi', firstName: 'Leila', birthDate: '1971-12-25', phone: '98 005 632', observations: 'Asthme. Allergie à l’aspirine.' },
	{ key: 'nizar', lastName: 'Chaabane', firstName: 'Nizar', birthDate: '1988-04-03', phone: '24 117 890', observations: '' },
	{ key: 'rim', lastName: 'Khelifi', firstName: 'Rim', birthDate: '2001-10-18', phone: '53 664 210', observations: 'Appareil orthodontique fixe.' },
	{ key: 'hedi', lastName: 'Sassi', firstName: 'Hédi', birthDate: '1955-06-07', phone: '71 234 567', observations: 'Cardiopathie valvulaire : antibioprophylaxie avant toute extraction. Prothèse amovible supérieure.' },
	{ key: 'mariem', lastName: 'Dridi', firstName: 'Mariem', birthDate: '1999-02-27', phone: '92 380 476', observations: '' },
	{ key: 'anis', lastName: 'Zouari', firstName: 'Anis', birthDate: '1983-08-15', phone: '58 209 731', observations: 'Fumeur (1 paquet par jour).' },
];

/**
 * Past sessions. `ago` = days before today; `rx` = a kit name or medicine names (the catalog's
 * usual dosage applies); `next` = the appointment booked at the end of the session.
 * Sessions in the last two months come from an appointment, as they would in real life.
 */
const VISITS = [
	{ who: 'amel', ago: 120, acts: ['Consultation', 'Radiographie panoramique', 'Détartrage et polissage'] },
	{ who: 'amel', ago: 45, acts: ['Traitement canalaire, séance 1'], rx: 'Allergie à la pénicilline', notes: 'Pulpite irréversible sur la 46.' },
	{ who: 'amel', ago: 31, acts: ['Traitement canalaire, séance 2', 'Obturation canalaire'] },

	{ who: 'mohamed', ago: 200, acts: ['Consultation', 'Radiographie panoramique'] },
	{ who: 'mohamed', ago: 190, acts: ['Surfaçage radiculaire'], notes: 'Parodontite modérée, secteurs 3 et 4.' },
	{ who: 'mohamed', ago: 60, acts: ['Extraction simple', 'Sutures'], rx: 'Après extraction', notes: 'Glycémie à jeun 1,32 g/L.' },
	{ who: 'mohamed', ago: 52, acts: ['Ablation des fils', 'Contrôle'] },

	{ who: 'sarra', ago: 12, acts: ['Détartrage', 'Blanchiment'], notes: 'Blanchiment ambulatoire, gouttières remises.', next: { in: 9, time: '11:00', reason: 'Blanchiment, contrôle' } },

	{ who: 'karim', ago: 90, acts: ['Consultation', 'Radiographie rétro-alvéolaire'] },
	{ who: 'karim', ago: 84, acts: ['Obturation composite'] },
	{ who: 'karim', ago: 6, acts: ["Incision d'abcès"], rx: 'Infection, abcès', notes: 'INR 2,4 le matin même.' },

	{ who: 'ines', ago: 22, acts: ['Consultation', 'Conseils hygiène', 'Détartrage'] },
	{ who: 'ines', ago: 3, acts: ['Pansement provisoire'], rx: ['Paracétamol 1 g'], notes: 'Carie profonde sur la 36. Soin définitif après contrôle.', next: { in: 10, time: '09:30', reason: 'Obturation composite' } },

	{ who: 'youssef', ago: 180, acts: ['Application de fluor', 'Scellement de sillons'] },
	{ who: 'youssef', ago: 9, acts: ['Pulpotomie'], notes: 'Très coopératif aujourd’hui.' },

	{ who: 'leila', ago: 150, acts: ['Détartrage et polissage'] },
	{ who: 'leila', ago: 40, acts: ['Préparation pour couronne', "Prise d'empreinte"] },
	{ who: 'leila', ago: 33, acts: ['Essayage de prothèse'] },
	{ who: 'leila', ago: 26, acts: ['Pose de couronne', 'Scellement'] },

	{ who: 'nizar', ago: 5, acts: ['Extraction de dent de sagesse', 'Sutures'], rx: 'Après extraction', notes: '38 incluse, extraction sans complication.', next: { in: 2, time: '15:30', reason: 'Ablation des fils', durationMin: 15 } },

	{ who: 'rim', ago: 62, acts: ['Détartrage', 'Conseils hygiène'], notes: 'Brossette interdentaire conseillée (bagues).' },

	{ who: 'hedi', ago: 100, acts: ['Consultation', "Prise d'empreinte"] },
	{ who: 'hedi', ago: 80, acts: ['Essayage de prothèse'] },
	{ who: 'hedi', ago: 70, acts: ['Ajustage de prothèse'] },
	{ who: 'hedi', ago: 2, acts: ['Extraction simple'], rx: ['Amoxicilline 1 g', 'Paracétamol 1 g', 'Chlorhexidine 0,12 % bain de bouche'], notes: "Antibioprophylaxie : amoxicilline 2 g une heure avant l'acte.", next: { in: 6, time: '10:00', reason: 'Contrôle cicatrisation', durationMin: 15 } },

	{ who: 'anis', ago: 365, acts: ['Détartrage'] },
	{ who: 'anis', ago: 36, acts: ['Détartrage et polissage', 'Conseils hygiène'], notes: 'Arrêt du tabac conseillé.' },
];

/** Booked without a session yet: today's agenda and the coming weeks. */
const APPOINTMENTS = [
	{ who: 'amel', in: 0, time: '09:00', durationMin: 60, reason: 'Préparation pour couronne' },
	{ who: 'karim', in: 0, time: '10:30', durationMin: 15, reason: 'Contrôle après abcès' },
	{ who: 'mohamed', in: 0, time: '11:00', reason: "Prise d'empreinte" },
	{ who: 'youssef', in: 0, time: '14:00', durationMin: 15, reason: 'Contrôle pulpotomie' },
	{ who: 'rim', in: 0, time: '15:00', reason: 'Détartrage' },
	{ who: 'mariem', in: 0, time: '16:30', reason: 'Première consultation : douleur molaire' },
	{ who: 'leila', in: 1, time: '09:30', durationMin: 15, reason: 'Contrôle couronne' },
	{ who: 'anis', in: 4, time: '17:00', reason: 'Contrôle' },
	{ who: 'mohamed', in: 14, time: '10:00', reason: 'Pose de couronne', durationMin: 45 },
	// History that didn't go as planned.
	{ who: 'nizar', in: -19, time: '10:00', reason: 'Consultation', status: 'MISSED' },
	{ who: 'anis', in: -8, time: '17:00', reason: 'Contrôle', status: 'CANCELLED' },
];

const SESSION_TIMES = ['09:00', '09:30', '10:30', '11:00', '14:00', '15:00', '16:00', '17:00'];

// --- Run
async function main() {
	({ accessToken: token } = await api('POST', '/api/v1/auth/login', { email: EMAIL, password: PASSWORD }));

	const existing = await api('GET', '/api/v1/patients?size=1');
	if (existing.totalItems > 0) {
		throw new Error(`This cabinet already has ${existing.totalItems} patient(s). The demo only fills an empty database.`);
	}

	const catalog = await api('GET', '/api/v1/catalog');
	const medicine = (name) => {
		const found = catalog.medicines.find((m) => m.name === name);
		if (!found) throw new Error(`Unknown medicine in the catalog: ${name}`);
		return { medicine: found.name, dosage: found.defaultDosage, duration: found.defaultDuration };
	};
	const prescription = (rx) => {
		if (!rx) return null;
		if (typeof rx === 'string') {
			const kit = catalog.kits.find((k) => k.name === rx);
			if (!kit) throw new Error(`Unknown kit in the catalog: ${rx}`);
			return { items: kit.items.map(({ medicine, dosage, duration }) => ({ medicine, dosage, duration })) };
		}
		return { items: rx.map(medicine) };
	};

	const ids = {};
	for (const { key, ...patient } of PATIENTS) {
		ids[key] = (await api('POST', '/api/v1/patients', patient)).id;
	}
	console.log(`${PATIENTS.length} patients`);

	// Oldest first, so each session sees the catalog as it was.
	const visits = [...VISITS].sort((a, b) => b.ago - a.ago);
	for (const [index, visit] of visits.entries()) {
		const patientId = ids[visit.who];
		let appointmentId = null;
		if (visit.ago <= 62) {
			const booked = await api('POST', '/api/v1/appointments', {
				patientId,
				startsAt: at(-visit.ago, SESSION_TIMES[index % SESSION_TIMES.length]),
				durationMin: 30,
				reason: visit.acts[0],
			});
			appointmentId = booked.appointment.id;
		}
		// Not marked printed: the API would stamp today's date on sessions from months ago.
		await api('POST', `/api/v1/patients/${patientId}/visits`, {
			date: day(-visit.ago),
			acts: visit.acts.map((act) => ({ act })),
			notes: visit.notes ?? '',
			prescription: prescription(visit.rx),
			nextAppointment: visit.next
				? { startsAt: at(visit.next.in, visit.next.time), durationMin: visit.next.durationMin ?? 30, reason: visit.next.reason }
				: null,
			appointmentId,
		});
	}
	console.log(`${VISITS.length} sessions`);

	for (const appointment of APPOINTMENTS) {
		const { appointment: booked } = await api('POST', '/api/v1/appointments', {
			patientId: ids[appointment.who],
			startsAt: at(appointment.in, appointment.time),
			durationMin: appointment.durationMin ?? 30,
			reason: appointment.reason,
		});
		if (appointment.status) {
			await api('PUT', `/api/v1/appointments/${booked.id}/status`, { status: appointment.status });
		}
	}
	console.log(`${APPOINTMENTS.length} more appointments (${APPOINTMENTS.filter((a) => a.in === 0).length} today)`);
	console.log('Demo data ready.');
}

main().catch((error) => {
	console.error(error.message);
	process.exit(1);
});
