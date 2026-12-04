import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { apiErrorMessage } from '../../core/api-error';
import { User } from '../../core/auth/auth.models';
import { UpdateMeRequest, UserService } from '../../core/user.service';

@Component({
  selector: 'app-account-page',
  imports: [ReactiveFormsModule],
  templateUrl: './account.page.html',
})
export class AccountPage {
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly user = signal<User | null>(null);
  protected readonly updateError = signal<string | null>(null);
  protected readonly updated = signal(false);
  protected readonly deleteError = signal<string | null>(null);

  protected readonly updateForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    newPassword: ['', [Validators.minLength(8), Validators.maxLength(72)]],
    currentPassword: ['', [Validators.required]],
  });
  protected readonly deleteForm = this.fb.group({
    currentPassword: ['', [Validators.required]],
  });

  constructor() {
    this.userService.getMe().subscribe({
      next: (user) => this.showUser(user),
      error: (err) => this.updateError.set(apiErrorMessage(err)),
    });
  }

  protected update(): void {
    this.updated.set(false);
    if (this.updateForm.invalid) {
      this.updateForm.markAllAsTouched();
      return;
    }
    this.updateError.set(null);
    const { name, email, newPassword, currentPassword } = this.updateForm.getRawValue();
    const request: UpdateMeRequest = { name: name.trim(), email, currentPassword };
    if (newPassword) {
      request.newPassword = newPassword;
    }
    this.userService.updateMe(request).subscribe({
      next: (user) => {
        this.showUser(user);
        this.updated.set(true);
      },
      error: (err) => this.updateError.set(apiErrorMessage(err)),
    });
  }

  protected deleteAccount(): void {
    if (this.deleteForm.invalid) {
      this.deleteForm.markAllAsTouched();
      return;
    }
    if (!confirm('¿Seguro que quieres eliminar tu cuenta? Se borrarán también tus billeteras.')) {
      return;
    }
    this.deleteError.set(null);
    this.userService.deleteMe(this.deleteForm.getRawValue().currentPassword).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (err) => this.deleteError.set(apiErrorMessage(err)),
    });
  }

  private showUser(user: User): void {
    this.user.set(user);
    this.updateForm.reset({ name: user.name, email: user.email, newPassword: '', currentPassword: '' });
  }
}
