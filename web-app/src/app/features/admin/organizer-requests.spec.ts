import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { OrganizerRequests } from './organizer-requests';

describe('OrganizerRequests', () => {
  const request = { id: 'r1', status: 'PENDING', applicantName: 'Sara', justification: 'Club' };

  it('sends a decision and loads the pending requests again', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const server = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(OrganizerRequests);
    const page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    server.expectOne('/api/v1/admin/organizer-requests?status=PENDING').flush([request]);
    await fixture.whenStable();

    page.querySelector<HTMLButtonElement>('button')!.click();
    const decision = server.expectOne('/api/v1/admin/organizer-requests/r1/decision');
    expect(decision.request.body).toEqual({ decision: 'APPROVE' });
    decision.flush({ ...request, status: 'APPROVED' });
    server.expectOne('/api/v1/admin/organizer-requests?status=PENDING').flush([]);
    await fixture.whenStable();

    expect(page.textContent).toContain('The request of Sara was approved.');
    expect(page.textContent).toContain('No request is waiting');
    server.verify();
  });
});
