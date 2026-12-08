import { getLocale, getTextDirection, locales, type Locale } from '$lib/paraglide/runtime';

// The interface is French only for now. Paraglide stays in place, so adding a language is:
// a locale in project.inlang/settings.json, a messages/<locale>.json file, and an Intl locale
// in format.ts.
export { getLocale, locales, type Locale };

export const textDirection = () => getTextDirection(getLocale());
