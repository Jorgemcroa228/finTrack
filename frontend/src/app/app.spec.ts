import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { App } from './app';

describe('App', () => {
  it('renders the navbar and the router outlet, without the sky band', async () => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('app-navbar')).not.toBeNull();
    expect(el.querySelector('router-outlet')).not.toBeNull();
    // Footer on every page, after the routed content (spec 007).
    expect(el.querySelector('router-outlet + app-footer')).not.toBeNull();
    // Assistant shortcut on every page (spec 009).
    expect(el.querySelector('app-assistant-fab a[href="/assistant"]')).not.toBeNull();
    // The sky band belongs to the home page only, not to the shell.
    expect(el.querySelector('[data-testid="sky-hero"]')).toBeNull();
    // The network background belongs to /login and /signup only (spec 006).
    expect(document.body.classList).not.toContain('has-auth-bg');
  });
});
