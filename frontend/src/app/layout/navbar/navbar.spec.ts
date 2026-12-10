import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { sessionToken } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { Navbar } from './navbar';

@Component({ template: '' })
class Stub {}

describe('Navbar', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [Navbar],
      providers: [
        provideRouter([
          { path: '', component: Stub },
          { path: 'login', component: Stub },
          { path: 'signup', component: Stub },
          { path: 'wallets', component: Stub },
          { path: 'assistant', component: Stub },
          { path: 'account', component: Stub },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
  });

  async function render(): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(Navbar);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  const links = (el: HTMLElement) =>
    Array.from(el.querySelectorAll('a, button')).map((node) => node.textContent?.trim());

  it('without session shows fintrack, Log in and Sign up', async () => {
    const el = await render();

    expect(el.querySelector('.brand')?.textContent).toContain('fintrack');
    expect(links(el)).toEqual(['fintrack', 'Log in', 'Sign up']);
  });

  it('without session Log in and Sign up use the sky button', async () => {
    const el = await render();
    const skyButtons = Array.from(el.querySelectorAll('a.sky-btn')).map((a) => a.textContent?.trim());

    expect(skyButtons).toEqual(['Log in', 'Sign up']);
    expect(el.querySelector('.logout-btn')).toBeNull();
  });

  it('with session Log out uses the square wave button', async () => {
    TestBed.inject(AuthService).setToken(sessionToken());
    const el = await render();

    expect(el.querySelector('button.logout-btn')?.textContent?.trim()).toBe('Log out');
    expect(el.querySelector('.sky-btn')).toBeNull();
  });

  it('with session shows the name and Log out but not Admin for a USER', async () => {
    TestBed.inject(AuthService).setToken(sessionToken('USER', 'Ana'));
    const el = await render();

    expect(el.querySelector('.user-name')?.textContent).toContain('Ana');
    expect(links(el)).toContain('Log out');
    expect(links(el)).not.toContain('Admin');
    expect(links(el)).not.toContain('Log in');
  });

  it('with session links to the dashboard (spec 005)', async () => {
    TestBed.inject(AuthService).setToken(sessionToken('USER', 'Ana'));
    const el = await render();
    const dashboard = Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.trim() === 'Dashboard');

    expect(dashboard?.getAttribute('href')).toBe('/dashboard');
    expect(links(el).indexOf('Dashboard')).toBeLessThan(links(el).indexOf('Wallets'));
  });

  it('without session has no dashboard link', async () => {
    expect(links(await render())).not.toContain('Dashboard');
  });

  it('shows Admin only for an ADMIN', async () => {
    TestBed.inject(AuthService).setToken(sessionToken('ADMIN', 'Root'));
    const el = await render();

    expect(links(el)).toContain('Admin');
  });

  describe('scroll visibility', () => {
    const header = (el: HTMLElement) => el.querySelector('header.navbar') as HTMLElement;
    const isShown = (el: HTMLElement) =>
      header(el).classList.contains('is-visible') && !header(el).hasAttribute('inert');
    const isHidden = (el: HTMLElement) =>
      !header(el).classList.contains('is-visible') && header(el).hasAttribute('inert');

    function setScroll(y: number): void {
      Object.defineProperty(window, 'scrollY', { value: y, configurable: true });
    }

    async function scrollTo(fixture: { whenStable(): Promise<unknown> }, y: number): Promise<void> {
      setScroll(y);
      window.dispatchEvent(new Event('scroll'));
      await fixture.whenStable();
    }

    afterEach(() => setScroll(0));

    async function renderAt(path: string, y = 0) {
      await TestBed.inject(Router).navigateByUrl(path);
      setScroll(y);
      const fixture = TestBed.createComponent(Navbar);
      await fixture.whenStable();
      return { fixture, el: fixture.nativeElement as HTMLElement };
    }

    it('on the home page is hidden and inert at the top', async () => {
      const { el } = await renderAt('/');

      expect(isHidden(el)).toBe(true);
    });

    it('on the home page appears at 1100px and hides again when scrolling back up', async () => {
      const { fixture, el } = await renderAt('/');

      await scrollTo(fixture, 300);
      expect(isHidden(el)).toBe(true);
      await scrollTo(fixture, 1099);
      expect(isHidden(el)).toBe(true);
      await scrollTo(fixture, 1100);
      expect(isShown(el)).toBe(true);
      await scrollTo(fixture, 500);
      expect(isHidden(el)).toBe(true);
    });

    it('on the home page starts visible if it loads already scrolled past 1100px', async () => {
      const { el } = await renderAt('/', 1200);

      expect(isShown(el)).toBe(true);
    });

    it('is visible from the top on every other page (spec 009)', async () => {
      const { fixture, el } = await renderAt('/wallets');
      const router = TestBed.inject(Router);

      for (const path of ['/wallets', '/login', '/signup', '/assistant', '/account']) {
        await router.navigateByUrl(path);
        await fixture.whenStable();
        expect(isShown(el)).toBe(true);
      }

      // And it stays visible while scrolling.
      await scrollTo(fixture, 50);
      expect(isShown(el)).toBe(true);
    });

    it('hides when going back to the home page at the top', async () => {
      const { fixture, el } = await renderAt('/wallets');
      expect(isShown(el)).toBe(true);

      await TestBed.inject(Router).navigateByUrl('/');
      await fixture.whenStable();
      expect(isHidden(el)).toBe(true);
    });
  });

  it('Log out ends the session and goes home', async () => {
    const auth = TestBed.inject(AuthService);
    auth.setToken(sessionToken());
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const el = await render();

    (Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.trim() === 'Log out') as HTMLButtonElement).click();

    expect(auth.isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/');
  });
});
