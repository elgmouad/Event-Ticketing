import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type BookingStatus = 'HELD' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';

export interface Booking {
  id: string;
  status: BookingStatus;
  eventId: string;
  eventTitle: string;
  categoryName: string;
  quantity: number;
  totalAmount: string;
  currency: string;
  expiresAt: string;
  createdAt: string;
}

export interface HoldRequest {
  eventId: string;
  categoryId: string;
  quantity: number;
}

@Injectable({ providedIn: 'root' })
export class BookingApi {
  private readonly http = inject(HttpClient);

  /** With the same key, a repeated request returns the first booking instead of creating another. */
  hold(request: HoldRequest, idempotencyKey: string): Observable<Booking> {
    return this.http.post<Booking>('/api/v1/bookings', request, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  get(id: string): Observable<Booking> {
    return this.http.get<Booking>(`/api/v1/bookings/${encodeURIComponent(id)}`);
  }
}
