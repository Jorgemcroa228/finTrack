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
    expect(el.querySelector('.wave-btn')).toBeNull();
  });

  it('with session Log out keeps the wave button', async () => {
    TestBed.inject(AuthService).setToken(sessionToken());
    const el = await render();

    expect(el.querySelector('button.wave-btn')?.textContent?.trim()).toBe('Log out');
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

    // Default thresholds are checked on an inner page; the home page has its own test.
    beforeEach(async () => {
      await TestBed.inject(Router).navigateByUrl('/wallets');
    });

    afterEach(() => setScroll(0));

    it('on the home page appears at 1100px instead of 300px', async () => {
      await TestBed.inject(Router).navigateByUrl('/');
      setScroll(0);
      const fixture = TestBed.createComponent(Navbar);
      await fixture.whenStable();
      const el = fixture.nativeElement as HTMLElement;

      await scrollTo(fixture, 300);
      expect(isHidden(el)).toBe(true);
      await scrollTo(fixture, 1099);
      expect(isHidden(el)).toBe(true);
      await scrollTo(fixture, 1100);
      expect(isShown(el)).toBe(true);
      await scrollTo(fixture, 500);
      expect(isHidden(el)).toBe(true);
    });

    it('is hidden and inert when the page loads at the top', async () => {
      setScroll(0);
      const el = await render();

      expect(isHidden(el)).toBe(true);
    });

    it('stays hidden at 299px and appears at 300px', async () => {
      setScroll(0);
      const fixture = TestBed.createComponent(Navbar);
      await fixture.whenStable();
      const el = fixture.nativeElement as HTMLElement;

      await scrollTo(fixture, 299);
      expect(isHidden(el)).toBe(true);

      await scrollTo(fixture, 300);
      expect(isShown(el)).toBe(true);
    });

    it('hides again when scrolling back up', async () => {
      setScroll(0);
      const fixture = TestBed.createComponent(Navbar);
      await fixture.whenStable();
      const el = fixture.nativeElement as HTMLElement;

      await scrollTo(fixture, 400);
      expect(isShown(el)).toBe(true);

      await scrollTo(fixture, 100);
      expect(isHidden(el)).toBe(true);
    });

    it('is visible from the top on /login and /signup, without scrolling (spec 006)', async () => {
      setScroll(0);
      const router = TestBed.inject(Router);
      const fixture = TestBed.createComponent(Navbar);
      const el = fixture.nativeElement as HTMLElement;

      for (const path of ['/login', '/signup']) {
        await router.navigateByUrl(path);
        await fixture.whenStable();
        expect(isShown(el)).toBe(true);
      }

      await router.navigateByUrl('/wallets');
      await fixture.whenStable();
      expect(isHidden(el)).toBe(true);
    });

    it('is visible from the top on /assistant and /account (spec 009)', async () => {
      setScroll(0);
      const router = TestBed.inject(Router);
      const fixture = TestBed.createComponent(Navbar);
      const el = fixture.nativeElement as HTMLElement;

      for (const path of ['/assistant', '/account']) {
        await router.navigateByUrl(path);
        await fixture.whenStable();
        expect(isShown(el)).toBe(true);
      }

      await router.navigateByUrl('/wallets');
      await fixture.whenStable();
      expect(isHidden(el)).toBe(true);
    });

    it('starts visible if the page loads already scrolled', async () => {
      setScroll(500);
      const el = await render();

      expect(isShown(el)).toBe(true);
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
