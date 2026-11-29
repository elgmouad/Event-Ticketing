import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Session } from '../../core/auth/session';
import { EventDetail } from './event-detail';

describe('EventDetail', () => {
  const details = (status: 'AVAILABLE' | 'UNKNOWN', available: number) => ({
    event: {
      id: '7',
      status: 'PUBLISHED',
      title: 'Cloud Day',
      type: 'OTHER',
      venue: 'Hall',
      startsAt: '2027-01-12T08:00:00Z',
      ticketCategories: [{ id: 'c1', name: 'Student', price: '5.00', currency: 'EUR' }],
    },
    availability: {
      status,
      categories: status === 'AVAILABLE' ? [{ categoryId: 'c1', available }] : [],
    },
  });
  let fixture: ComponentFixture<EventDetail>;
  let server: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } },
        },
      ],
    });
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => server.verify());

  async function show(body: object): Promise<void> {
    fixture = TestBed.createComponent(EventDetail);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    server.expectOne('/api/v1/events/7/details').flush(body);
    await fixture.whenStable();
  }

  function signInAsCustomer(): void {
    const session = TestBed.inject(Session);
    session.signIn('sara@demo.test', 'a-long-demo-password').subscribe();
    server.expectOne('/api/v1/auth/login').flush({ accessToken: 'token' });
    server.expectOne('/api/v1/auth/me').flush({ name: 'Sara', roles: ['CUSTOMER'] });
  }

  it('shows the remaining tickets and invites a visitor to sign in', async () => {
    await show(details('AVAILABLE', 33));

    expect(page.textContent).toContain('33 left');
    expect(page.textContent).toContain('Sign in to book');
  });

  it('shows the event when the remaining tickets are unknown', async () => {
    await show(details('UNKNOWN', 0));

    expect(page.querySelector('h1')?.textContent).toContain('Cloud Day');
    expect(page.textContent).toContain('unknown');
    expect(page.querySelector('app-hold-form')).toBeNull();
  });

  it('marks a category without tickets as sold out', async () => {
    await show(details('AVAILABLE', 0));

    expect(page.textContent).toContain('Sold out');
  });

  it('offers four tickets at most and repeats a failed request with the same key', async () => {
    signInAsCustomer();
    await show(details('AVAILABLE', 33));
    const button = page.querySelector<HTMLButtonElement>('app-hold-form button')!;
    expect(page.querySelectorAll('option')).toHaveLength(4);

    button.click();
    const first = server.expectOne('/api/v1/bookings');
    first.flush(null, { status: 503, statusText: 'Unavailable' });
    await fixture.whenStable();
    button.click();
    const second = server.expectOne('/api/v1/bookings');

    expect(second.request.headers.get('Idempotency-Key')).toBe(
      first.request.headers.get('Idempotency-Key'),
    );
    expect(second.request.body).toEqual({ eventId: '7', categoryId: 'c1', quantity: 1 });
    second.flush({ detail: 'Not enough tickets.' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    // The stock is loaded again after a refusal.
    server.expectOne('/api/v1/events/7/details').flush(details('AVAILABLE', 2));
  });
});
