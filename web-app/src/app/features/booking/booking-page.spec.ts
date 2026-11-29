import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { BookingPage } from './booking-page';

describe('BookingPage', () => {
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
  });

  async function pageFor(expiresInSeconds: number, status = 'HELD'): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(BookingPage);
    await fixture.whenStable();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/v1/bookings/b1')
      .flush({
        id: 'b1',
        status,
        eventId: '7',
        eventTitle: 'Cloud Day',
        quantity: 2,
        expiresAt: new Date(Date.now() + expiresInSeconds * 1000).toISOString(),
      });
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('counts down the time of a hold', async () => {
    const page = await pageFor(600);

    expect(page.querySelector('[role="timer"]')?.textContent).toMatch(/^(10:00|9:59)$/);
  });

  it('says that the time has ended', async () => {
    const page = await pageFor(-5);

    expect(page.querySelector('[role="timer"]')).toBeNull();
    expect(page.textContent).toContain('has ended');
  });

  it('explains an expired booking', async () => {
    const page = await pageFor(-5, 'EXPIRED');

    expect(page.textContent).toContain('not completed in time');
    expect(page.querySelector('[role="timer"]')).toBeNull();
  });
});
