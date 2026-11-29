import { Routes } from '@angular/router';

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
    path: '**',
    title: 'Page not found | Event Ticketing',
    loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
  },
];
