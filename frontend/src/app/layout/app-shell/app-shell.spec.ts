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
  });
});
