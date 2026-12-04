import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { sessionToken } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { Navbar } from './navbar';

describe('Navbar', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [Navbar],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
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
    expect(el.querySelector('a.wave-btn')).not.toBeNull();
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
