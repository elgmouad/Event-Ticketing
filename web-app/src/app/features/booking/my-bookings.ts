import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking, BookingApi } from '../../core/bookings/booking.api';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-my-bookings',
  templateUrl: './my-bookings.html',
})
export class MyBookings implements OnInit {
  private readonly api = inject(BookingApi);

  protected readonly bookings = signal<Booking[] | null>(null);
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.api.list().subscribe({
      next: (bookings) => this.bookings.set(bookings),
      error: () => this.errorMessage.set('Your bookings could not be loaded. Try again later.'),
    });
  }
}
