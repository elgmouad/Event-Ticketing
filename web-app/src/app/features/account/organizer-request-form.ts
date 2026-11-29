import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { problemOf } from '../../core/api/problem-details';
import { OrganizerRequestApi } from '../../core/auth/organizer-request.api';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-organizer-request-form',
  templateUrl: './organizer-request-form.html',
})
export class OrganizerRequestForm {
  private readonly api = inject(OrganizerRequestApi);

  protected readonly form = inject(NonNullableFormBuilder).group({
    justification: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(500)]],
  });
  protected readonly sending = signal(false);
  protected readonly sent = signal(false);
  protected readonly errorMessage = signal('');

  protected invalid(): boolean {
    const control = this.form.controls.justification;
    return control.invalid && control.touched;
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.sending()) {
      return;
    }
    this.sending.set(true);
    this.errorMessage.set('');
    this.api.submit(this.form.getRawValue().justification).subscribe({
      next: () => this.sent.set(true),
      error: (error: unknown) => {
        this.sending.set(false);
        const status = error instanceof HttpErrorResponse ? error.status : 0;
        this.errorMessage.set(
          status === 409 || status === 400
            ? (problemOf(error).detail ?? 'The request was refused.')
            : 'The request could not be sent. Try again later.',
        );
      },
    });
  }
}
