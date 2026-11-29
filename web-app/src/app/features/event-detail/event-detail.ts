import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EventApi, UniversityEvent } from '../../core/events/event.api';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-event-detail',
  templateUrl: './event-detail.html',
})
export class EventDetail implements OnInit {
  private readonly api = inject(EventApi);
  private readonly eventId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';

  protected readonly event = signal<UniversityEvent | null>(null);
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.api.get(this.eventId).subscribe({
      next: (event) => this.event.set(event),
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
}
