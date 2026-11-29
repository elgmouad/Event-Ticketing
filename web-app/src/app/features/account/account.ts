import { Component, inject } from '@angular/core';
import { Session } from '../../core/auth/session';
import { OrganizerRequestForm } from './organizer-request-form';

@Component({
  imports: [OrganizerRequestForm],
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
      @if (session.hasRole('CUSTOMER') && !session.hasRole('ORGANIZER')) {
        <app-organizer-request-form />
      }
    }
  `,
})
export class AccountPage {
  protected readonly session = inject(Session);
}
