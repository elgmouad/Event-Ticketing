import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { authInterceptor } from './auth.interceptor';
import { safeReturnUrl } from './return-url';
import { Session } from './session';

describe('Session', () => {
  let session: Session;
  let http: HttpClient;
  let server: HttpTestingController;
  const account = { id: '1', name: 'Sara', email: 'sara@demo.test', roles: ['CUSTOMER'] };
  const tokens = (accessToken: string) => ({ accessToken, tokenType: 'Bearer', expiresIn: 900 });
  const unauthorized = { status: 401, statusText: 'Unauthorized' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    session = TestBed.inject(Session);
    http = TestBed.inject(HttpClient);
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => server.verify());

  function signIn(): void {
    session.signIn('sara@demo.test', 'a-long-demo-password').subscribe();
    server.expectOne('/api/v1/auth/login').flush(tokens('first'));
    server.expectOne('/api/v1/auth/me').flush(account);
  }

  it('opens a session and sends the token to the API only', () => {
    signIn();
    expect(session.signedIn()).toBe(true);
    expect(session.hasRole('CUSTOMER')).toBe(true);
    expect(session.hasRole('ADMIN')).toBe(false);

    http.get('/api/v1/bookings').subscribe();
    http.get('https://example.com/api/other').subscribe();

    const api = server.expectOne('/api/v1/bookings');
    expect(api.request.headers.get('Authorization')).toBe('Bearer first');
    const other = server.expectOne('https://example.com/api/other');
    expect(other.request.headers.has('Authorization')).toBe(false);
    api.flush([]);
    other.flush([]);
  });

  it('refreshes once for parallel refused requests and repeats them', () => {
    signIn();
    const results: unknown[] = [];
    http.get('/api/v1/bookings').subscribe((value) => results.push(value));
    http.get('/api/v1/events').subscribe((value) => results.push(value));
    server.expectOne('/api/v1/bookings').flush(null, unauthorized);
    server.expectOne('/api/v1/events').flush(null, unauthorized);

    server.expectOne('/api/v1/auth/refresh').flush(tokens('second'));

    for (const url of ['/api/v1/bookings', '/api/v1/events']) {
      const repeated = server.expectOne(url);
      expect(repeated.request.headers.get('Authorization')).toBe('Bearer second');
      repeated.flush(url);
    }
    expect(results).toHaveLength(2);
  });

  it('ends the session when it cannot be refreshed', () => {
    signIn();
    let status = 0;
    http.get('/api/v1/bookings').subscribe({ error: (error) => (status = error.status) });
    server.expectOne('/api/v1/bookings').flush(null, unauthorized);

    server.expectOne('/api/v1/auth/refresh').flush(null, unauthorized);

    expect(status).toBe(401);
    expect(session.signedIn()).toBe(false);
  });

  it('forgets the account after sign out', () => {
    signIn();

    session.signOut().subscribe();
    server.expectOne('/api/v1/auth/logout').flush(null, { status: 204, statusText: 'No Content' });

    expect(session.signedIn()).toBe(false);
    expect(session.accessToken()).toBeNull();
  });

  it('only returns to pages of this application', () => {
    expect(safeReturnUrl('/account')).toBe('/account');
    expect(safeReturnUrl(null)).toBe('/');
    expect(safeReturnUrl('https://evil.example')).toBe('/');
    expect(safeReturnUrl('//evil.example')).toBe('/');
    expect(safeReturnUrl('/\\evil.example')).toBe('/');
  });
});
