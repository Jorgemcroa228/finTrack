import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { apiErrorMessage } from '../../core/api-error';
import { AdminService, AdminUser } from '../../core/admin.service';
import { Role } from '../../core/auth/auth.models';

@Component({
  selector: 'app-admin-users-page',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './admin-users.page.html',
  styleUrl: './admin-users.page.css',
})
export class AdminUsersPage {
  private readonly adminService = inject(AdminService);

  protected readonly users = signal<AdminUser[]>([]);
  protected readonly editingId = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly editForm = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    role: ['USER' as Role, [Validators.required]],
  });

  constructor() {
    this.adminService.list().subscribe({
      next: (users) => this.users.set(users),
      error: (err) => this.error.set(apiErrorMessage(err)),
    });
  }

  protected edit(user: AdminUser): void {
    this.error.set(null);
    this.editingId.set(user.id);
    this.editForm.reset({ name: user.name, email: user.email, role: user.role });
  }

  protected cancel(): void {
    this.editingId.set(null);
  }

  protected save(id: number): void {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }
    this.error.set(null);
    const { name, email, role } = this.editForm.getRawValue();
    this.adminService.update(id, { name: name.trim(), email, role }).subscribe({
      next: (updated) => {
        this.users.update((list) => list.map((u) => (u.id === id ? updated : u)));
        this.editingId.set(null);
      },
      error: (err) => this.error.set(apiErrorMessage(err)),
    });
  }

  protected remove(user: AdminUser): void {
    if (!confirm(`¿Eliminar a ${user.name} (${user.email}) y todas sus billeteras?`)) {
      return;
    }
    this.error.set(null);
    this.adminService.remove(user.id).subscribe({
      next: () => this.users.update((list) => list.filter((u) => u.id !== user.id)),
      error: (err) => this.error.set(apiErrorMessage(err)),
    });
  }
}
