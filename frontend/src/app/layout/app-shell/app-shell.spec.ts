import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Component } from '@angular/core';

import { AppShell } from './app-shell';

@Component({ template: 'dash' })
class Stub {}

describe('AppShell', () => {
  it('shows the finance menu and marks the current page', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'dashboard', component: Stub }])],
    });
    const router = TestBed.inject(Router);
    const fixture = TestBed.createComponent(AppShell);
    await router.navigateByUrl('/dashboard');
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const links = Array.from(el.querySelectorAll('nav ul a'));

    expect(links.map((a) => a.textContent?.trim())).toEqual([
      'Dashboard', 'Ingresos', 'Gastos', 'Asistente', 'Billeteras', 'Cuenta',
    ]);
    expect(links[0].getAttribute('aria-current')).toBe('page');
    expect(el.querySelector('router-outlet')).not.toBeNull();
    expect(el.querySelector('.shell')!.classList).not.toContain('has-navbar');
  });

  it('leaves room for the site navbar only on /assistant (spec 009)', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([
        { path: 'dashboard', component: Stub },
        { path: 'assistant', component: Stub },
      ])],
    });
    const router = TestBed.inject(Router);
    const fixture = TestBed.createComponent(AppShell);
    const shell = () => (fixture.nativeElement as HTMLElement).querySelector('.shell')!;

    await router.navigateByUrl('/assistant');
    await fixture.whenStable();
    expect(shell().classList).toContain('has-navbar');

    await router.navigateByUrl('/dashboard');
    await fixture.whenStable();
    expect(shell().classList).not.toContain('has-navbar');
  });
});
