import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { problemOf } from '../../core/api/problem-details';
import { EventApi, UniversityEvent } from '../../core/events/event.api';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-my-events',
  templateUrl: './my-events.html',
})
export class MyEvents implements OnInit {
  private readonly api = inject(EventApi);

  protected readonly events = signal<UniversityEvent[] | null>(null);
  protected readonly errorMessage = signal('');
  protected readonly publishing = signal('');

  ngOnInit(): void {
    this.load();
  }

  protected publish(event: UniversityEvent): void {
    this.errorMessage.set('');
    this.publishing.set(event.id);
    this.api.publish(event.id).subscribe({
      next: () => {
        this.publishing.set('');
        this.load();
      },
      error: (error: unknown) => {
        this.publishing.set('');
        this.errorMessage.set(
          `“${event.title}” was not published. ${problemOf(error).detail ?? 'Try again later.'}`,
        );
      },
    });
  }

  private load(): void {
    this.api.ownEvents().subscribe({
      next: (events) => this.events.set(events),
      error: () => this.errorMessage.set('Your events could not be loaded. Try again later.'),
    });
  }
}
