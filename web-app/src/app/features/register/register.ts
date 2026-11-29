import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { problemOf } from '../../core/api/problem-details';
import { Account, AccountApi } from '../../core/auth/account.api';

@Component({
  imports: [ReactiveFormsModule, RouterLink],
  selector: 'app-register',
  templateUrl: './register.html',
})
export class Register {
  private readonly accounts = inject(AccountApi);

  protected readonly form = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]],
  });
  protected readonly sending = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly created = signal<Account | null>(null);

  protected invalid(field: 'name' | 'email' | 'password'): boolean {
    const control = this.form.controls[field];
    return control.invalid && control.touched;
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.sending()) {
      return;
    }
    this.sending.set(true);
    this.errorMessage.set('');
    this.accounts.register(this.form.getRawValue()).subscribe({
      next: (account) => {
        this.sending.set(false);
        this.form.reset();
        this.created.set(account);
      },
      error: (error: unknown) => {
        this.sending.set(false);
        this.errorMessage.set(this.messageFor(error));
      },
    });
  }

  private messageFor(error: unknown): string {
    const status = error instanceof HttpErrorResponse ? error.status : 0;
    if (status === 400 || status === 409) {
      return problemOf(error).detail ?? 'Check the information you entered.';
    }
    return 'The account could not be created. Try again later.';
  }
}
