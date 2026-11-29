import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Booking, BookingApi } from '../../core/bookings/booking.api';

/** One booking. While tickets are held, it shows the time that remains. */
@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-booking-page',
  templateUrl: './booking-page.html',
})
export class BookingPage implements OnInit {
  private readonly api = inject(BookingApi);
  private readonly bookingId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';

  protected readonly booking = signal<Booking | null>(null);
  protected readonly errorMessage = signal('');
  private readonly now = signal(Date.now());

  protected readonly secondsLeft = computed(() => {
    const booking = this.booking();
    return booking
      ? Math.max(0, Math.ceil((Date.parse(booking.expiresAt) - this.now()) / 1000))
      : 0;
  });
  protected readonly timeLeft = computed(() => {
    const seconds = this.secondsLeft();
    return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
  });

  constructor() {
    // The browser clock is only used for display: the service decides when a hold expires.
    const timer = setInterval(() => this.now.set(Date.now()), 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.api.get(this.bookingId).subscribe({
      next: (booking) => {
        this.errorMessage.set('');
        this.now.set(Date.now());
        this.booking.set(booking);
      },
      error: (error: unknown) =>
        this.errorMessage.set(
          error instanceof HttpErrorResponse && error.status === 404
            ? 'This booking does not exist.'
            : 'The booking could not be loaded. Try again later.',
        ),
    });
  }
}
