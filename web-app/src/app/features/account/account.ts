import { Component, inject } from '@angular/core';
import { Session } from '../../core/auth/session';

@Component({
  selector: 'app-account',
  template: `
    <h1>My account</h1>
    @if (session.account(); as account) {
      <dl>
        <dt>Name</dt>
        <dd>{{ account.name }}</dd>
        <dt>Email</dt>
        <dd>{{ account.email }}</dd>
        <dt>Roles</dt>
        <dd>{{ account.roles.join(', ') }}</dd>
      </dl>
    }
  `,
})
export class AccountPage {
  protected readonly session = inject(Session);
}
