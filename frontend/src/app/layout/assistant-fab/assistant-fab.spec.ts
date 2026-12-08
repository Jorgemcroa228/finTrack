import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AssistantFab } from './assistant-fab';

@Component({ template: '' })
class Stub {}

describe('AssistantFab', () => {
  async function setup() {
    TestBed.configureTestingModule({
      imports: [AssistantFab],
      providers: [provideRouter([{ path: 'assistant', component: Stub }, { path: 'wallets', component: Stub }])],
    });
    const fixture = TestBed.createComponent(AssistantFab);
    await fixture.whenStable();
    return { fixture, router: TestBed.inject(Router), el: fixture.nativeElement as HTMLElement };
  }

  it('renders an accessible link to the assistant', async () => {
    const { el } = await setup();
    const link = el.querySelector('a.assistant-fab');

    expect(link).not.toBeNull();
    expect(link!.getAttribute('aria-label')).toBe('Abrir el asistente');
    expect(link!.getAttribute('href')).toBe('/assistant');
  });

  it('hides the decorative animation from screen readers', async () => {
    const { el } = await setup();
    expect(el.querySelector('.spinner')!.getAttribute('aria-hidden')).toBe('true');
  });

  it('navigates to /assistant on click and stays visible there', async () => {
    const { fixture, router, el } = await setup();
    await router.navigateByUrl('/wallets');

    (el.querySelector('a.assistant-fab') as HTMLAnchorElement).click();
    await fixture.whenStable();

    expect(router.url).toBe('/assistant');
    expect(el.querySelector('a.assistant-fab')).not.toBeNull();
  });
});
