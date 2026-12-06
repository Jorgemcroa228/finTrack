import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { API, clickButton } from '../../../testing/test-helpers';
import { AssistantPage } from './assistant.page';

describe('AssistantPage', () => {
  let fixture: ComponentFixture<AssistantPage>;
  let el: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AssistantPage);
    el = fixture.nativeElement;
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  const messages = () => Array.from(el.querySelectorAll('[data-testid="message"] p')).map((p) => p.textContent);

  async function type(text: string) {
    const input = el.querySelector('#assistant-message') as HTMLInputElement;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  it('shows the four example questions', () => {
    expect(Array.from(el.querySelectorAll('.chip')).map((b) => b.textContent?.trim())).toEqual([
      '¿Cuánto dinero tengo disponible?',
      '¿Cuánto he gastado este mes?',
      '¿En qué categoría gasto más dinero?',
      '¿Cuáles son mis gastos de alimentación?',
    ]);
  });

  it('sends an example question, shows "Pensando…" and the answer', async () => {
    clickButton(el, '¿Cuánto dinero tengo disponible?');
    await fixture.whenStable();
    expect(el.querySelector('[role="status"]')?.textContent).toContain('Pensando');

    const req = http.expectOne(`${API}/assistant/chat`);
    expect(req.request.body).toEqual({ message: '¿Cuánto dinero tengo disponible?', history: [] });
    req.flush({ answer: 'Tienes $ 1.799,50 disponibles.', toolsUsed: ['getBalance'] });
    await fixture.whenStable();

    expect(messages()).toEqual(['¿Cuánto dinero tengo disponible?', 'Tienes $ 1.799,50 disponibles.']);
    expect(el.textContent).toContain('Consultado: getBalance');
    expect(el.querySelector('[role="status"]')).toBeNull();
  });

  it('sends the previous turns as history', async () => {
    await type('Hola');
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    http.expectOne(`${API}/assistant/chat`).flush({ answer: 'Hola, ¿qué quieres saber?', toolsUsed: [] });
    await fixture.whenStable();

    await type('¿Y este mes?');
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    const req = http.expectOne(`${API}/assistant/chat`);

    expect(req.request.body.history).toEqual([
      { role: 'user', text: 'Hola' },
      { role: 'model', text: 'Hola, ¿qué quieres saber?' },
    ]);
    req.flush({ answer: 'Ok', toolsUsed: [] });
  });

  it('shows the error when the assistant is unavailable', async () => {
    clickButton(el, '¿En qué categoría gasto más dinero?');
    http
      .expectOne(`${API}/assistant/chat`)
      .flush({ error: 'El asistente no está disponible en este momento' }, { status: 503, statusText: 'Unavailable' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('no está disponible');
  });
});
