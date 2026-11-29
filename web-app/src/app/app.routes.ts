import { Routes } from '@angular/router';
import { signedInGuard } from './core/auth/auth.guards';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Home | Event Ticketing',
    loadComponent: () => import('./features/home/home').then((m) => m.Home),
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
    path: '**',
    title: 'Page not found | Event Ticketing',
    loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
  },
];
