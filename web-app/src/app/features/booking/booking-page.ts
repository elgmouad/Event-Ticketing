import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { problemOf } from '../../core/api/problem-details';
import { Booking, BookingApi, HistoryEntry } from '../../core/bookings/booking.api';
import { newRequestKey } from '../../core/bookings/request-key';

const STEPS: Record<HistoryEntry['type'], string> = {
  TicketsHeld: 'Tickets held',
  BookingConfirmed: 'Booking confirmed',
  BookingCancelled: 'Booking cancelled',
  HoldExpired: 'Hold expired',
};

/** One booking. While tickets are held, it shows the time that remains. */
@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-booking-page',
  templateUrl: './booking-page.html',
})
export class BookingPage implements OnInit {
  private readonly api = inject(BookingApi);
  private readonly bookingId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';
  /** The same key for every attempt to confirm: a lost answer cannot confirm twice. */
  private readonly checkoutKey = newRequestKey();

  protected readonly steps = STEPS;
  protected readonly booking = signal<Booking | null>(null);
  protected readonly history = signal<HistoryEntry[]>([]);
  protected readonly errorMessage = signal('');
  protected readonly actionMessage = signal('');
  protected readonly sending = signal(false);
  protected readonly askingToCancel = signal(false);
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
        this.loadHistory();
      },
      error: (error: unknown) =>
        this.errorMessage.set(
          error instanceof HttpErrorResponse && error.status === 404
            ? 'This booking does not exist.'
            : 'The booking could not be loaded. Try again later.',
        ),
    });
  }

  protected confirm(): void {
    this.send(this.api.checkout(this.bookingId, this.checkoutKey));
  }

  protected cancel(): void {
    this.send(this.api.cancel(this.bookingId));
  }

  private send(command: Observable<Booking>): void {
    if (this.sending()) {
      return;
    }
    this.sending.set(true);
    this.actionMessage.set('');
    command.subscribe({
      next: () => this.finish(),
      error: (error: unknown) => {
        const refused = error instanceof HttpErrorResponse && error.status === 409;
        this.actionMessage.set(
          refused
            ? (problemOf(error).detail ?? 'The booking could not be changed.')
            : 'The booking could not be changed. Try again.',
        );
        this.finish();
      },
    });
  }

  /** The state is read again, so that the page shows what the service saved. */
  private finish(): void {
    this.sending.set(false);
    this.askingToCancel.set(false);
    this.load();
  }

  private loadHistory(): void {
    this.api.history(this.bookingId).subscribe({
      next: (history) => this.history.set(history),
      // The booking is still useful without its history.
      error: () => this.history.set([]),
    });
  }
}
