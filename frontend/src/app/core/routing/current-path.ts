import { Signal, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router } from '@angular/router';
import { filter, map } from 'rxjs';

/** Path of a router URL, without query string or hash. */
export function pathOf(url: string): string {
  return url.split(/[?#]/)[0];
}

/**
 * Current route path as a signal, updated after every navigation.
 * Must be called in an injection context (constructor or field initializer).
 */
export function currentPathSignal(): Signal<string> {
  const router = inject(Router);
  return toSignal(
    router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map(() => pathOf(router.url)),
    ),
    { initialValue: pathOf(router.url) },
  );
}
