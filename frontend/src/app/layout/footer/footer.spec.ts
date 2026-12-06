import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { sessionToken } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { Footer } from './footer';

describe('Footer', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  async function render(): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(Footer);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  const sectionLinks = (el: HTMLElement) => Array.from(el.querySelectorAll('nav li a')).map((a) => a.textContent?.trim());

  it('shows the brand, what FinTrack is, the trust message and the current year', async () => {
    const el = await render();

    expect(el.querySelector('.brand')?.textContent).toContain('fintrack');
    expect(el.textContent).toContain('Sistema de gestión de gastos personales.');
    expect(el.textContent).toContain('Tus datos son solo tuyos');
    expect(el.querySelector('.copy')?.textContent).toContain(`© ${new Date().getFullYear()} FinTrack`);
  });

  it('shows what FinTrack offers', async () => {
    const el = await render();

    expect(Array.from(el.querySelectorAll('.features li')).map((li) => li.textContent?.trim())).toEqual([
      'Registra ingresos y gastos por categoría',
      'Consulta tu balance en el dashboard',
      'Pregúntale a tu asistente con IA',
    ]);
  });

  it('without session links to home, log in and sign up', async () => {
    const el = await render();

    expect(sectionLinks(el)).toEqual(['Inicio', 'Log in', 'Sign up']);
  });

  it('with session links to the private sections', async () => {
    TestBed.inject(AuthService).setToken(sessionToken());
    const el = await render();

    expect(sectionLinks(el)).toEqual(['Dashboard', 'Ingresos', 'Gastos', 'Asistente', 'Billeteras', 'Cuenta']);
  });
});
