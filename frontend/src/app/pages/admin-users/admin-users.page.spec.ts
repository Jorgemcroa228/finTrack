import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { API, clickButton, typeInto } from '../../../testing/test-helpers';
import { AdminUsersPage } from './admin-users.page';

describe('AdminUsersPage', () => {
  const admin = { id: 1, name: 'Root', email: 'admin@mail.com', role: 'ADMIN', createdAt: '2026-12-01T10:00:00', walletCount: 0 };
  const ana = { id: 2, name: 'Ana', email: 'ana@mail.com', role: 'USER', createdAt: '2026-12-02T10:00:00', walletCount: 3 };
  let fixture: ComponentFixture<AdminUsersPage>;
  let el: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [AdminUsersPage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AdminUsersPage);
    el = fixture.nativeElement;
    http.expectOne(`${API}/admin/users`).flush([admin, ana]);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
  });

  const rows = () => Array.from(el.querySelectorAll('[data-testid="user-row"]'));
  const rowOf = (email: string) => rows().find((r) => r.textContent?.includes(email)) as HTMLElement;

  it('lists all users with their wallet count', () => {
    expect(rows().length).toBe(2);
    expect(rowOf('ana@mail.com').textContent).toContain('3');
  });

  it('edits the role of a user', async () => {
    clickButton(rowOf('ana@mail.com'), 'Editar');
    await fixture.whenStable();
    typeInto(el, '[data-testid="edit-row"] select', 'ADMIN');
    clickButton(el, 'Guardar');

    const req = http.expectOne(`${API}/admin/users/2`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ name: 'Ana', email: 'ana@mail.com', role: 'ADMIN' });
    req.flush({ ...ana, role: 'ADMIN' });
    await fixture.whenStable();

    expect(rowOf('ana@mail.com').textContent).toContain('ADMIN');
  });

  it('shows the 409 error when the last admin would be demoted', async () => {
    clickButton(rowOf('admin@mail.com'), 'Editar');
    await fixture.whenStable();
    typeInto(el, '[data-testid="edit-row"] select', 'USER');
    clickButton(el, 'Guardar');

    http
      .expectOne(`${API}/admin/users/1`)
      .flush({ error: 'Debe quedar al menos un administrador' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Debe quedar al menos un administrador');
  });

  it('deletes a user after confirming', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    clickButton(rowOf('ana@mail.com'), 'Eliminar');

    const req = http.expectOne(`${API}/admin/users/2`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(rows().length).toBe(1);
  });

  it('does not delete when the confirmation is cancelled', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    clickButton(rowOf('ana@mail.com'), 'Eliminar');

    http.expectNone(`${API}/admin/users/2`);
  });
});
