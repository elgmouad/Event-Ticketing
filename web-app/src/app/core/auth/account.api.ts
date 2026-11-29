import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type Role = 'CUSTOMER' | 'ORGANIZER' | 'ADMIN';

export interface Account {
  id: string;
  name: string;
  email: string;
  roles: Role[];
}

export interface Registration {
  name: string;
  email: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AccountApi {
  private readonly http = inject(HttpClient);

  register(registration: Registration): Observable<Account> {
    return this.http.post<Account>('/api/v1/auth/register', registration);
  }
}
