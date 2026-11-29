import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, finalize, map, Observable, of, shareReplay, switchMap, tap } from 'rxjs';
import { Account, Role } from './account.api';

interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

/**
 * The signed-in session. The access token is kept in memory only; the refresh token is in a cookie that
 * scripts cannot read.
 */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly http = inject(HttpClient);

  private token: string | null = null;
  private pendingRefresh: Observable<string> | null = null;
  private readonly currentAccount = signal<Account | null>(null);

  readonly account = this.currentAccount.asReadonly();
  readonly signedIn = computed(() => this.currentAccount() !== null);

  accessToken(): string | null {
    return this.token;
  }

  hasRole(role: Role): boolean {
    return this.currentAccount()?.roles.includes(role) ?? false;
  }

  signIn(email: string, password: string): Observable<Account> {
    return this.http
      .post<TokenResponse>('/api/v1/auth/login', { email, password })
      .pipe(switchMap((tokens) => this.loadAccount(tokens)));
  }

  /** Reopens the session after a page load. It never fails: without a session the visitor stays anonymous. */
  restore(): Observable<void> {
    if (!document.cookie.includes('XSRF-TOKEN=')) {
      return of(undefined);
    }
    return this.refresh().pipe(
      switchMap(() => this.http.get<Account>('/api/v1/auth/me')),
      tap((account) => this.currentAccount.set(account)),
      map(() => undefined),
      catchError(() => {
        this.clear();
        return of(undefined);
      }),
    );
  }

  /**
   * Requests a new access token. Callers share one request: each refresh token works only once, so two
   * parallel refreshes would end the session.
   */
  refresh(): Observable<string> {
    this.pendingRefresh ??= this.http.post<TokenResponse>('/api/v1/auth/refresh', null).pipe(
      map((tokens) => (this.token = tokens.accessToken)),
      finalize(() => (this.pendingRefresh = null)),
      shareReplay({ bufferSize: 1, refCount: false }),
    );
    return this.pendingRefresh;
  }

  signOut(): Observable<void> {
    return this.http.post<void>('/api/v1/auth/logout', null).pipe(tap(() => this.clear()));
  }

  clear(): void {
    this.token = null;
    this.currentAccount.set(null);
  }

  private loadAccount(tokens: TokenResponse): Observable<Account> {
    this.token = tokens.accessToken;
    return this.http
      .get<Account>('/api/v1/auth/me')
      .pipe(tap((account) => this.currentAccount.set(account)));
  }
}
