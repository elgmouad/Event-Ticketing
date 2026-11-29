import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Register } from './register';

describe('Register', () => {
  let fixture: ComponentFixture<Register>;
  let server: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Register);
    server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => server.verify());

  function fill(id: string, value: string): void {
    const input = page.querySelector<HTMLInputElement>(`#${id}`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  async function submit(): Promise<void> {
    page.querySelector<HTMLButtonElement>('button')!.click();
    await fixture.whenStable();
  }

  function fillValidData(): void {
    fill('name', 'Sara Demo');
    fill('email', 'sara@demo.test');
    fill('password', 'a-long-demo-password');
  }

  it('sends nothing while the data is invalid', async () => {
    fill('email', 'not-an-email');
    fill('password', 'short');

    await submit();

    server.expectNone('/api/v1/auth/register');
    expect(page.querySelector('#name-error')).not.toBeNull();
    expect(page.querySelector('#email-error')).not.toBeNull();
  });

  it('creates the account and confirms it', async () => {
    fillValidData();
    await submit();

    const request = server.expectOne('/api/v1/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Sara Demo',
      email: 'sara@demo.test',
      password: 'a-long-demo-password',
    });
    request.flush(
      { id: '1', name: 'Sara Demo', email: 'sara@demo.test', roles: ['CUSTOMER'] },
      { status: 201, statusText: 'Created' },
    );
    await fixture.whenStable();

    expect(page.querySelector('[role="status"]')?.textContent).toContain('sara@demo.test');
  });

  it('shows why an already registered email is refused', async () => {
    fillValidData();
    await submit();

    server
      .expectOne('/api/v1/auth/register')
      .flush(
        { detail: 'An account already exists for this email address.' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('already exists');
  });

  it('does not show technical details of a server failure', async () => {
    fillValidData();
    await submit();

    server
      .expectOne('/api/v1/auth/register')
      .flush({ detail: 'internal detail' }, { status: 503, statusText: 'Unavailable' });
    await fixture.whenStable();

    const alert = page.querySelector('[role="alert"]')?.textContent;
    expect(alert).toContain('Try again later');
    expect(alert).not.toContain('internal detail');
  });
});
