import { DOCUMENT, DestroyRef, Renderer2, inject } from '@angular/core';

/** Class on <body> that shows the blue network background (spec 006). */
export const AUTH_BG_CLASS = 'has-auth-bg';

/**
 * Shows the Log in / Sign up background on <body> while the calling page
 * exists, and removes it when the page is destroyed. Call it from a
 * component constructor.
 */
export function useAuthBackground(): void {
  const body = inject(DOCUMENT).body;
  const renderer = inject(Renderer2);
  renderer.addClass(body, AUTH_BG_CLASS);
  inject(DestroyRef).onDestroy(() => renderer.removeClass(body, AUTH_BG_CLASS));
}
