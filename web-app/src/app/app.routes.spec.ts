import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';

describe('Routes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  async function headingAt(url: string): Promise<string | undefined> {
    const harness = await RouterTestingHarness.create(url);
    await harness.fixture.whenStable();
    return harness.routeNativeElement?.querySelector('h1')?.textContent?.trim();
  }

  it('shows the home page at the root path', async () => {
    expect(await headingAt('/')).toBe('University events');
  });

  it('shows the not found page for an unknown path', async () => {
    expect(await headingAt('/unknown')).toBe('Page not found');
  });
});
