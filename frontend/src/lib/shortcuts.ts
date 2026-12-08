/**
 * App-wide single-key shortcuts (no modifier), ignored while typing in a field so they never
 * eat a letter:
 *   /  search patients        n  new patient
 */
type KeyInput = Pick<KeyboardEvent, 'key' | 'ctrlKey' | 'metaKey' | 'altKey' | 'defaultPrevented' | 'target'>;

export function isTypingTarget(target: EventTarget | null): boolean {
	const element = target as { tagName?: string; isContentEditable?: boolean } | null;
	return !!element && (!!element.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(element.tagName ?? ''));
}

/** `dialogOpen`: an open dialog owns the keyboard. */
export function shortcutFor(event: KeyInput, dialogOpen = false): 'search' | 'new-patient' | null {
	if (dialogOpen || event.defaultPrevented || event.ctrlKey || event.metaKey || event.altKey) return null;
	if (isTypingTarget(event.target)) return null;
	if (event.key === '/') return 'search';
	if (event.key === 'n' || event.key === 'N') return 'new-patient';
	return null;
}
