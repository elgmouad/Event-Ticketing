import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Home } from './home';

describe('Home', () => {
  let fixture: ComponentFixture<Home>;
  let server: HttpTestingController;
  let page: HTMLElement;
  const result = (titles: string[], totalPages = 1) => ({
    items: titles.map((title) => ({
      id: title,
      title,
      type: 'OTHER',
      venue: 'Hall',
      startsAt: '2027-01-12T08:00:00Z',
    })),
    page: 0,
    size: 10,
    totalItems: titles.length,
    totalPages,
  });

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Home);
    server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => server.verify());

  const first = () => server.expectOne('/api/v1/events?page=0&size=10');

  it('lists the published events', async () => {
    first().flush(result(['Cloud Day']));
    await fixture.whenStable();

    expect(page.querySelector('h2')?.textContent).toContain('Cloud Day');
  });

  it('searches with the entered text and cancels the previous search', async () => {
    const initial = first();
    const input = page.querySelector<HTMLInputElement>('input[type="search"]')!;
    input.value = ' cloud ';
    input.dispatchEvent(new Event('input'));

    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();

    expect(initial.cancelled).toBe(true);
    server.expectOne('/api/v1/events?page=0&size=10&q=cloud').flush(result([]));
    await fixture.whenStable();
    expect(page.textContent).toContain('No event matches');
  });

  it('opens the next page', async () => {
    first().flush(result(['Cloud Day'], 2));
    await fixture.whenStable();

    const buttons = [...page.querySelectorAll<HTMLButtonElement>('nav button')];
    buttons.find((button) => button.textContent?.trim() === 'Next')!.click();

    server.expectOne('/api/v1/events?page=1&size=10').flush(result(['Other'], 2));
  });

  it('reports that the events cannot be loaded', async () => {
    first().flush(null, { status: 503, statusText: 'Unavailable' });
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')).not.toBeNull();
  });
});
