/**
 * Locks the app after a while without activity, so patient files don't stay on screen when the
 * computer is left alone. The lock survives a reload (it's remembered in localStorage) and
 * follows across tabs. Unlocking asks for the password again; the session itself is kept.
 *
 * It hides the screen; it doesn't revoke tokens. Signing out does.
 */
const STORAGE_KEY = 'my-cabinet.locked';
const ACTIVITY = ['pointerdown', 'keydown', 'wheel', 'touchstart', 'mousemove'] as const;

class IdleLock {
	locked = $state(false);
	#minutes = 0;
	#timer: ReturnType<typeof setTimeout> | undefined;
	#lastActivity = 0;

	/** Starts watching activity; `minutes` 0 turns the timer off (manual locking still works). */
	start(minutes: number): () => void {
		this.#minutes = minutes;
		this.locked = read() === '1';
		const onActivity = () => {
			// mousemove fires a lot: re-arm at most once a second.
			const now = Date.now();
			if (this.locked || now - this.#lastActivity < 1000) return;
			this.#lastActivity = now;
			this.#arm();
		};
		const onStorage = (event: StorageEvent) => {
			if (event.key === STORAGE_KEY) this.locked = event.newValue === '1';
			if (!this.locked) this.#arm();
		};
		for (const type of ACTIVITY) window.addEventListener(type, onActivity, { passive: true });
		window.addEventListener('storage', onStorage);
		this.#arm();
		return () => {
			clearTimeout(this.#timer);
			for (const type of ACTIVITY) window.removeEventListener(type, onActivity);
			window.removeEventListener('storage', onStorage);
		};
	}

	lock() {
		this.locked = true;
		clearTimeout(this.#timer);
		write('1');
	}

	unlock() {
		this.locked = false;
		write(null);
		this.#arm();
	}

	/** On sign-out: the next person signs in to an unlocked app. */
	clear() {
		this.locked = false;
		write(null);
	}

	#arm() {
		clearTimeout(this.#timer);
		if (this.#minutes > 0 && !this.locked) this.#timer = setTimeout(() => this.lock(), this.#minutes * 60_000);
	}
}

function read(): string | null {
	try {
		return localStorage.getItem(STORAGE_KEY);
	} catch {
		return null;
	}
}

function write(value: string | null) {
	try {
		if (value === null) localStorage.removeItem(STORAGE_KEY);
		else localStorage.setItem(STORAGE_KEY, value);
	} catch {
		// Private mode or blocked storage: the lock still works for this page.
	}
}

export const idleLock = new IdleLock();
