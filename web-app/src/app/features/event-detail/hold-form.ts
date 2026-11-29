import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, output, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { problemOf } from '../../core/api/problem-details';
import { Session } from '../../core/auth/session';
import { BookingApi } from '../../core/bookings/booking.api';
import { newRequestKey } from '../../core/bookings/request-key';

/** BR-03: a booking covers 1 to 4 tickets of one category. */
const MAXIMUM_PER_BOOKING = 4;

@Component({
  imports: [RouterLink],
  selector: 'app-hold-form',
  templateUrl: './hold-form.html',
})
export class HoldForm {
  readonly eventId = input.required<string>();
  readonly categoryId = input.required<string>();
  readonly categoryName = input.required<string>();
  readonly available = input.required<number>();
  /** The stock shown is no longer right. */
  readonly stockChanged = output<void>();

  protected readonly session = inject(Session);
  protected readonly router = inject(Router);
  private readonly api = inject(BookingApi);

  protected readonly quantities = computed(() =>
    Array.from(
      { length: Math.min(this.available(), MAXIMUM_PER_BOOKING) },
      (_, index) => index + 1,
    ),
  );
  protected readonly quantity = signal(1);
  protected readonly sending = signal(false);
  protected readonly errorMessage = signal('');

  /** Kept while the same request is retried, so that a lost answer cannot create two bookings. */
  private requestKey = newRequestKey();

  protected choose(value: string): void {
    this.quantity.set(Number(value));
    this.requestKey = newRequestKey();
  }

  protected hold(): void {
    if (this.sending()) {
      return;
    }
    this.sending.set(true);
    this.errorMessage.set('');
    const request = {
      eventId: this.eventId(),
      categoryId: this.categoryId(),
      quantity: Math.min(this.quantity(), this.available()),
    };
    this.api.hold(request, this.requestKey).subscribe({
      next: (booking) => void this.router.navigate(['/bookings', booking.id]),
      error: (error: unknown) => {
        this.sending.set(false);
        const status = error instanceof HttpErrorResponse ? error.status : 0;
        if (status === 409) {
          // The refusal is final: a later attempt is a new request.
          this.requestKey = newRequestKey();
          this.errorMessage.set(problemOf(error).detail ?? 'The tickets cannot be held.');
          this.stockChanged.emit();
        } else {
          this.errorMessage.set('The tickets could not be held. Try again.');
        }
      },
    });
  }
}
