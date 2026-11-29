import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { problemOf } from '../../core/api/problem-details';
import {
  Decision,
  OrganizerRequest,
  OrganizerRequestApi,
} from '../../core/auth/organizer-request.api';

/** The review page of the administrator. */
@Component({
  imports: [DatePipe],
  selector: 'app-organizer-requests',
  templateUrl: './organizer-requests.html',
})
export class OrganizerRequests implements OnInit {
  private readonly api = inject(OrganizerRequestApi);

  protected readonly requests = signal<OrganizerRequest[] | null>(null);
  /** The identifier of the request whose decision is being sent. */
  protected readonly deciding = signal<string | null>(null);
  protected readonly message = signal('');
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.load();
  }

  protected decide(request: OrganizerRequest, decision: Decision): void {
    if (this.deciding()) {
      return;
    }
    this.deciding.set(request.id);
    this.message.set('');
    this.errorMessage.set('');
    this.api.decide(request.id, decision).subscribe({
      next: (decided) => {
        this.message.set(
          `The request of ${decided.applicantName} was ${decided.status.toLowerCase()}.`,
        );
        this.deciding.set(null);
        this.load();
      },
      error: (error: unknown) => {
        const processed = error instanceof HttpErrorResponse && error.status === 409;
        this.errorMessage.set(
          processed
            ? (problemOf(error).detail ?? 'This request was already processed.')
            : 'The decision could not be saved. Try again.',
        );
        this.deciding.set(null);
        this.load();
      },
    });
  }

  private load(): void {
    this.api.pending().subscribe({
      next: (requests) => this.requests.set(requests),
      error: () => this.errorMessage.set('The requests could not be loaded. Try again later.'),
    });
  }
}
