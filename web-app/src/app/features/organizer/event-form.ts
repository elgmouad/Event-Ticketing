import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormArray, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { problemOf } from '../../core/api/problem-details';
import {
  EVENT_TYPES,
  EventApi,
  EventDraft,
  EventType,
  TicketCategory,
  UniversityEvent,
} from '../../core/events/event.api';
import { toIso, toLocalInput } from '../../core/events/local-date-time';

@Component({
  imports: [ReactiveFormsModule, RouterLink],
  selector: 'app-event-form',
  templateUrl: './event-form.html',
})
export class EventForm implements OnInit {
  private readonly api = inject(EventApi);
  private readonly router = inject(Router);
  private readonly builder = inject(NonNullableFormBuilder);

  /** Empty when a new event is created. */
  private readonly eventId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  private version = 0;

  protected readonly types = EVENT_TYPES;
  protected readonly editing = this.eventId !== null;
  protected readonly ready = signal(!this.editing);
  protected readonly sending = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly problems = signal<string[]>([]);

  protected readonly form = this.builder.group({
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(150)]],
    description: ['', Validators.maxLength(4000)],
    type: this.builder.control<EventType>('CONFERENCE'),
    venue: ['', Validators.maxLength(200)],
    startsAt: ['', Validators.required],
    ticketCategories: new FormArray<ReturnType<EventForm['categoryGroup']>>([]),
  });

  get categories() {
    return this.form.controls.ticketCategories;
  }

  ngOnInit(): void {
    if (this.eventId === null) {
      this.addCategory();
      return;
    }
    this.api.get(this.eventId).subscribe({
      next: (event) => this.fill(event),
      error: () => this.errorMessage.set('The event could not be loaded.'),
    });
  }

  protected addCategory(): void {
    this.categories.push(this.categoryGroup());
  }

  protected removeCategory(index: number): void {
    this.categories.removeAt(index);
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    this.problems.set([]);
    if (this.form.invalid) {
      this.errorMessage.set('Check the title, the start date and the ticket categories.');
      return;
    }
    if (this.sending()) {
      return;
    }
    this.sending.set(true);
    this.errorMessage.set('');
    const request =
      this.eventId === null
        ? this.api.create(this.draft())
        : this.api.update(this.eventId, this.version, this.draft());
    request.subscribe({
      next: () => void this.router.navigateByUrl('/organizer/events'),
      error: (error: unknown) => {
        this.sending.set(false);
        this.showFailure(error);
      },
    });
  }

  private showFailure(error: unknown): void {
    const status = error instanceof HttpErrorResponse ? error.status : 0;
    const problem = problemOf(error);
    this.errorMessage.set(
      [400, 404, 409, 412].includes(status) && problem.detail
        ? problem.detail
        : 'The event could not be saved. Try again later.',
    );
    this.problems.set(problem.errors?.map((item) => `${item.field}: ${item.message}`) ?? []);
  }

  private categoryGroup(category?: TicketCategory) {
    return this.builder.group({
      id: this.builder.control<string | null>(category?.id ?? null),
      name: [category?.name ?? '', [Validators.required, Validators.maxLength(60)]],
      price: [
        category?.price ?? '0.00',
        [Validators.required, Validators.pattern(/^\d{1,8}(\.\d{1,2})?$/)],
      ],
      currency: ['EUR'],
      capacity: [
        category?.capacity ?? 50,
        [Validators.required, Validators.min(1), Validators.max(100000)],
      ],
    });
  }

  private fill(event: UniversityEvent): void {
    this.version = event.version;
    this.form.patchValue({
      title: event.title,
      description: event.description ?? '',
      type: event.type,
      venue: event.venue ?? '',
      startsAt: toLocalInput(event.startsAt),
    });
    this.categories.clear();
    event.ticketCategories.forEach((category) =>
      this.categories.push(this.categoryGroup(category)),
    );
    this.ready.set(true);
  }

  private draft(): EventDraft {
    const value = this.form.getRawValue();
    return { ...value, startsAt: toIso(value.startsAt) };
  }
}
