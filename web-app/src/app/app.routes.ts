import { Routes } from '@angular/router';
import { roleGuard, signedInGuard } from './core/auth/auth.guards';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Home | Event Ticketing',
    loadComponent: () => import('./features/home/home').then((m) => m.Home),
  },
  {
    path: 'events/:id',
    title: 'Event | Event Ticketing',
    loadComponent: () => import('./features/event-detail/event-detail').then((m) => m.EventDetail),
  },
  {
    path: 'bookings',
    title: 'My bookings | Event Ticketing',
    canActivate: [roleGuard('CUSTOMER')],
    loadComponent: () => import('./features/booking/my-bookings').then((m) => m.MyBookings),
  },
  {
    path: 'bookings/:id',
    title: 'Booking | Event Ticketing',
    canActivate: [signedInGuard],
    loadComponent: () => import('./features/booking/booking-page').then((m) => m.BookingPage),
  },
  {
    path: 'register',
    title: 'Create an account | Event Ticketing',
    loadComponent: () => import('./features/register/register').then((m) => m.Register),
  },
  {
    path: 'sign-in',
    title: 'Sign in | Event Ticketing',
    loadComponent: () => import('./features/sign-in/sign-in').then((m) => m.SignIn),
  },
  {
    path: 'account',
    title: 'My account | Event Ticketing',
    canActivate: [signedInGuard],
    loadComponent: () => import('./features/account/account').then((m) => m.AccountPage),
  },
  {
    path: 'organizer/events',
    title: 'My events | Event Ticketing',
    canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./features/organizer/my-events').then((m) => m.MyEvents),
  },
  {
    path: 'organizer/events/new',
    title: 'Create an event | Event Ticketing',
    canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./features/organizer/event-form').then((m) => m.EventForm),
  },
  {
    path: 'organizer/events/:id/edit',
    title: 'Edit event | Event Ticketing',
    canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./features/organizer/event-form').then((m) => m.EventForm),
  },
  {
    path: 'admin/organizer-requests',
    title: 'Organizer requests | Event Ticketing',
    canActivate: [roleGuard('ADMIN')],
    loadComponent: () =>
      import('./features/admin/organizer-requests').then((m) => m.OrganizerRequests),
  },
  {
    path: '**',
    title: 'Page not found | Event Ticketing',
    loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
  },
];
