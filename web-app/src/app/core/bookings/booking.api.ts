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

export interface HistoryEntry {
  version: number;
  type: 'TicketsHeld' | 'BookingConfirmed' | 'BookingCancelled' | 'HoldExpired';
  occurredAt: string;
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

  list(): Observable<Booking[]> {
    return this.http.get<Booking[]>('/api/v1/bookings');
  }

  history(id: string): Observable<HistoryEntry[]> {
    return this.http.get<HistoryEntry[]>(`/api/v1/bookings/${encodeURIComponent(id)}/history`);
  }

  checkout(id: string, idempotencyKey: string): Observable<Booking> {
    return this.http.post<Booking>(`/api/v1/bookings/${encodeURIComponent(id)}/checkout`, null, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  cancel(id: string): Observable<Booking> {
    return this.http.post<Booking>(`/api/v1/bookings/${encodeURIComponent(id)}/cancellation`, null);
  }

  get(id: string): Observable<Booking> {
    return this.http.get<Booking>(`/api/v1/bookings/${encodeURIComponent(id)}`);
  }
}
