import { Component, Injector, runInInjectionContext } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { currentPathSignal, pathOf } from './current-path';

@Component({ template: '' })
class Stub {}

describe('currentPathSignal', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'assistant', component: Stub }, { path: 'wallets', component: Stub }])],
    });
  });

  it('starts with the current path and follows navigations', async () => {
    const path = runInInjectionContext(TestBed.inject(Injector), () => currentPathSignal());
    expect(path()).toBe('/');

    await TestBed.inject(Router).navigateByUrl('/assistant');
    expect(path()).toBe('/assistant');

    await TestBed.inject(Router).navigateByUrl('/wallets?tab=1#top');
    expect(path()).toBe('/wallets');
  });

  it('drops query string and hash', () => {
    expect(pathOf('/login?next=%2F#form')).toBe('/login');
    expect(pathOf('/')).toBe('/');
  });
});
