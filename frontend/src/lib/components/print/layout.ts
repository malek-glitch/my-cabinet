/**
 * Where the prescription lands on the pre-printed template. Every value is a runtime setting
 * (backend Setting.kt, `print.*`), read from the public config and edited under
 * Settings → Printing. Distances are millimetres from the sheet's top-left corner.
 */
export type Paper = 'A5' | 'A4_TOP';

export interface PrintLayout {
	paper: Paper;
	nameTop: number;
	nameLeft: number;
	dateTop: number;
	dateLeft: number;
	bodyTop: number;
	bodyLeft: number;
	bodyWidth: number;
	bodyHeight: number;
	fontSize: number;
	showAge: boolean;
}

export const PAPER: Record<Paper, { width: number; height: number; page: string }> = {
	A5: { width: 148, height: 210, page: 'A5 portrait' },
	// Full A4 sheets with the template on the top half: same coordinates, A4 page.
	A4_TOP: { width: 210, height: 297, page: 'A4 portrait' },
};

export const DEFAULT_LAYOUT: PrintLayout = {
	paper: 'A5',
	nameTop: 42,
	nameLeft: 18,
	dateTop: 42,
	dateLeft: 100,
	bodyTop: 58,
	bodyLeft: 15,
	bodyWidth: 118,
	bodyHeight: 120,
	fontSize: 11,
	showAge: true,
};

/** The numeric fields, in the order the settings page shows them. */
export const LAYOUT_NUMBERS = [
	'nameTop',
	'nameLeft',
	'dateTop',
	'dateLeft',
	'bodyTop',
	'bodyLeft',
	'bodyWidth',
	'bodyHeight',
	'fontSize',
] as const satisfies (keyof PrintLayout)[];

export const settingKey = (field: keyof PrintLayout) => `print.${field}`;

export function layoutFromSettings(settings: Record<string, unknown>): PrintLayout {
	const layout = { ...DEFAULT_LAYOUT };
	const paper = settings[settingKey('paper')];
	if (paper === 'A5' || paper === 'A4_TOP') layout.paper = paper;
	for (const field of LAYOUT_NUMBERS) {
		const value = settings[settingKey(field)];
		if (typeof value === 'number' && Number.isFinite(value)) layout[field] = value;
	}
	if (typeof settings[settingKey('showAge')] === 'boolean') layout.showAge = settings[settingKey('showAge')] as boolean;
	return layout;
}

export interface SheetContent {
	patientName: string;
	age: number | null;
	date: string;
	items: { medicine: string; dosage: string; duration: string }[];
}
