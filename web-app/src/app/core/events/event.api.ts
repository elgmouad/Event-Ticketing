import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export const EVENT_TYPES = ['CONFERENCE', 'WORKSHOP', 'CONCERT', 'SPORT', 'OTHER'] as const;
export type EventType = (typeof EVENT_TYPES)[number];
export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELLED';

export interface TicketCategory {
  id: string;
  name: string;
  price: string;
  currency: string;
  capacity: number;
}

export interface UniversityEvent {
  id: string;
  status: EventStatus;
  version: number;
  title: string;
  description: string | null;
  type: EventType;
  venue: string | null;
  startsAt: string;
  ticketCategories: TicketCategory[];
}

export interface EventDraft {
  title: string;
  description: string;
  type: EventType;
  venue: string;
  startsAt: string;
  ticketCategories: (Omit<TicketCategory, 'id'> & { id: string | null })[];
}

export interface EventDetails {
  event: UniversityEvent;
  availability: {
    status: 'AVAILABLE' | 'UNKNOWN';
    categories: { categoryId: string; available: number }[];
  };
}

export interface EventPage {
  items: UniversityEvent[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface EventSearch {
  q: string;
  type: EventType | '';
  page: number;
}

@Injectable({ providedIn: 'root' })
export class EventApi {
  private readonly http = inject(HttpClient);

  search(search: EventSearch): Observable<EventPage> {
    const params: Record<string, string | number> = { page: search.page, size: 10 };
    if (search.q.trim()) {
      params['q'] = search.q.trim();
    }
    if (search.type) {
      params['type'] = search.type;
    }
    return this.http.get<EventPage>('/api/v1/events', { params });
  }

  get(id: string): Observable<UniversityEvent> {
    return this.http.get<UniversityEvent>(`/api/v1/events/${encodeURIComponent(id)}`);
  }

  /** The event together with its remaining tickets, composed by the gateway. */
  details(id: string): Observable<EventDetails> {
    return this.http.get<EventDetails>(`/api/v1/events/${encodeURIComponent(id)}/details`);
  }

  ownEvents(): Observable<UniversityEvent[]> {
    return this.http.get<UniversityEvent[]>('/api/v1/organizer/events');
  }

  create(draft: EventDraft): Observable<UniversityEvent> {
    return this.http.post<UniversityEvent>('/api/v1/events', draft);
  }

  /** The version is sent back so that a change made in the meantime is not overwritten. */
  update(id: string, version: number, draft: EventDraft): Observable<UniversityEvent> {
    return this.http.put<UniversityEvent>(`/api/v1/events/${encodeURIComponent(id)}`, draft, {
      headers: { 'If-Match': `"${version}"` },
    });
  }

  publish(id: string): Observable<UniversityEvent> {
    return this.http.post<UniversityEvent>(
      `/api/v1/events/${encodeURIComponent(id)}/publication`,
      null,
    );
  }
}
