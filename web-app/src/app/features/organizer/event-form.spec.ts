import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { toIso, toLocalInput } from '../../core/events/local-date-time';
import { EventForm } from './event-form';

describe('EventForm', () => {
  const event = {
    id: '7',
    status: 'DRAFT',
    version: 3,
    title: 'Cloud Native Day',
    description: 'Containers.',
    type: 'CONFERENCE',
    venue: 'Auditorium A',
    startsAt: '2027-01-12T08:00:00Z',
    ticketCategories: [{ id: 'c1', name: 'Student', price: '5.00', currency: 'EUR', capacity: 9 }],
  };
  let fixture: ComponentFixture<EventForm>;
  let server: HttpTestingController;
  let page: HTMLElement;

  async function open(id: string | null): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    });
    fixture = TestBed.createComponent(EventForm);
    server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  }

  afterEach(() => server.verify());

  async function save(): Promise<void> {
    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  it('does not send an incomplete form', async () => {
    await open(null);

    await save();

    expect(page.querySelector('[role="alert"]')).not.toBeNull();
  });

  it('sends the loaded version when an event is changed', async () => {
    await open('7');
    server.expectOne('/api/v1/events/7').flush(event);
    await fixture.whenStable();

    await save();

    const request = server.expectOne('/api/v1/events/7');
    expect(request.request.method).toBe('PUT');
    expect(request.request.headers.get('If-Match')).toBe('"3"');
    expect(request.request.body.ticketCategories[0]).toEqual({
      id: 'c1',
      name: 'Student',
      price: '5.00',
      currency: 'EUR',
      capacity: 9,
    });
    request.flush(
      { detail: 'The event was changed in the meantime.' },
      { status: 412, statusText: 'Precondition Failed' },
    );
    await fixture.whenStable();
    expect(page.querySelector('[role="alert"]')?.textContent).toContain('in the meantime');
  });

  it('keeps the same moment when a date goes through the form', () => {
    expect(toIso(toLocalInput('2027-01-12T08:00:00Z'))).toBe('2027-01-12T08:00:00.000Z');
  });
});
