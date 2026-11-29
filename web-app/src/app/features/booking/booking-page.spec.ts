import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { BookingPage } from './booking-page';

describe('BookingPage', () => {
  let fixture: ComponentFixture<BookingPage>;
  let server: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: 'b1' }) } },
        },
      ],
    });
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => server.verify());

  function booking(status: string, expiresInSeconds: number, totalAmount = '0.00') {
    return {
      id: 'b1',
      status,
      eventId: '7',
      eventTitle: 'Cloud Day',
      quantity: 2,
      totalAmount,
      currency: 'EUR',
      expiresAt: new Date(Date.now() + expiresInSeconds * 1000).toISOString(),
    };
  }

  async function answer(body: object): Promise<void> {
    server.expectOne('/api/v1/bookings/b1').flush(body);
    server
      .expectOne('/api/v1/bookings/b1/history')
      .flush([{ version: 1, type: 'TicketsHeld', occurredAt: '2027-01-10T09:15:00Z' }]);
    await fixture.whenStable();
  }

  async function show(body: object): Promise<void> {
    fixture = TestBed.createComponent(BookingPage);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    await answer(body);
  }

  function button(label: string): HTMLButtonElement | undefined {
    return [...page.querySelectorAll('button')].find((item) => item.textContent?.trim() === label);
  }

  it('counts down the time of a hold and shows its history', async () => {
    await show(booking('HELD', 600));

    expect(page.querySelector('[role="timer"]')?.textContent).toMatch(/^(10:00|9:59)$/);
    expect(page.textContent).toContain('Tickets held');
  });

  it('offers no action when the time has ended', async () => {
    await show(booking('HELD', -5));

    expect(page.textContent).toContain('has ended');
    expect(button('Confirm booking')).toBeUndefined();
    expect(button('Cancel booking')).toBeUndefined();
  });

  it('explains an expired booking', async () => {
    await show(booking('EXPIRED', -5));

    expect(page.textContent).toContain('not completed in time');
  });

  it('confirms a free booking with an idempotency key', async () => {
    await show(booking('HELD', 600));

    button('Confirm booking')!.click();
    const checkout = server.expectOne('/api/v1/bookings/b1/checkout');
    expect(checkout.request.headers.get('Idempotency-Key')).toBeTruthy();
    checkout.flush(booking('CONFIRMED', 600));
    await answer(booking('CONFIRMED', 600));

    expect(page.textContent).toContain('Your booking is confirmed.');
  });

  it('does not offer to confirm a paid booking', async () => {
    await show(booking('HELD', 600, '10.00'));

    expect(button('Confirm booking')).toBeUndefined();
    expect(page.textContent).toContain('payment is not available yet');
  });

  it('cancels only after a second click and shows why it was refused', async () => {
    await show(booking('CONFIRMED', 600));

    button('Cancel booking')!.click();
    await fixture.whenStable();
    server.expectNone('/api/v1/bookings/b1/cancellation');
    button('Yes, cancel it')!.click();
    server
      .expectOne('/api/v1/bookings/b1/cancellation')
      .flush({ detail: 'The event has started.' }, { status: 409, statusText: 'Conflict' });
    await answer(booking('CONFIRMED', 600));

    expect(page.textContent).toContain('The event has started.');
  });
});
