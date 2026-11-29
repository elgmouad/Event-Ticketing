import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EventApi, EventDetails } from '../../core/events/event.api';
import { HoldForm } from './hold-form';

@Component({
  imports: [DatePipe, HoldForm, RouterLink],
  selector: 'app-event-detail',
  templateUrl: './event-detail.html',
})
export class EventDetail implements OnInit {
  private readonly api = inject(EventApi);
  private readonly eventId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';

  protected readonly details = signal<EventDetails | null>(null);
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.api.details(this.eventId).subscribe({
      next: (details) => this.details.set(details),
      error: (error: unknown) => {
        // 400 means that the address does not contain a valid identifier.
        const missing =
          error instanceof HttpErrorResponse && (error.status === 404 || error.status === 400);
        this.errorMessage.set(
          missing
            ? 'This event does not exist.'
            : 'The event could not be loaded. Try again later.',
        );
      },
    });
  }

  /** Undefined when the number of remaining tickets is not known. */
  protected available(categoryId: string): number | undefined {
    return this.details()?.availability.categories.find((item) => item.categoryId === categoryId)
      ?.available;
  }
}
