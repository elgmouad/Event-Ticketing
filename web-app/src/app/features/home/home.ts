import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, map, of, startWith, Subject, switchMap } from 'rxjs';
import {
  EVENT_TYPES,
  EventApi,
  EventPage,
  EventSearch,
  EventType,
} from '../../core/events/event.api';

/** The catalogue of published events. */
@Component({
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  selector: 'app-home',
  templateUrl: './home.html',
})
export class Home {
  private readonly api = inject(EventApi);
  private readonly builder = inject(NonNullableFormBuilder);

  protected readonly types = EVENT_TYPES;
  protected readonly form = this.builder.group({
    q: '',
    type: this.builder.control<EventType | ''>(''),
  });
  protected readonly result = signal<EventPage | null>(null);
  protected readonly failed = signal(false);

  private current: EventSearch = { q: '', type: '', page: 0 };
  private readonly searches = new Subject<EventSearch>();

  constructor() {
    this.searches
      .pipe(
        startWith(this.current),
        // A newer search cancels the previous one, so an old answer can never replace a newer one.
        switchMap((search) =>
          this.api.search(search).pipe(
            map((page) => ({ page, failed: false })),
            catchError(() => of({ page: null, failed: true })),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ page, failed }) => {
        this.result.set(page);
        this.failed.set(failed);
      });
  }

  protected search(): void {
    this.show({ ...this.form.getRawValue(), page: 0 });
  }

  protected goTo(page: number): void {
    this.show({ ...this.current, page });
  }

  private show(search: EventSearch): void {
    this.current = search;
    this.searches.next(search);
  }
}
