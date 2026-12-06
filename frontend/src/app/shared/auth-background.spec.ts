import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';

import { AUTH_BG_CLASS, useAuthBackground } from './auth-background';

@Component({ template: '' })
class PageWithBackground {
  constructor() {
    useAuthBackground();
  }
}

describe('useAuthBackground', () => {
  it('adds the class to <body> while the page exists and removes it on destroy', () => {
    const fixture = TestBed.createComponent(PageWithBackground);
    expect(document.body.classList).toContain(AUTH_BG_CLASS);

    fixture.destroy();
    expect(document.body.classList).not.toContain(AUTH_BG_CLASS);
  });
});
