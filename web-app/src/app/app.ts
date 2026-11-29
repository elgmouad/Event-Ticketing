import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { Session } from './core/auth/session';

@Component({
  imports: [RouterLink, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  protected readonly session = inject(Session);
  private readonly router = inject(Router);

  protected readonly signOutFailed = signal(false);

  protected signOut(): void {
    this.signOutFailed.set(false);
    this.session.signOut().subscribe({
      next: () => void this.router.navigateByUrl('/'),
      // The cookie may still be valid: staying signed in is more honest than pretending to be signed out.
      error: () => this.signOutFailed.set(true),
    });
  }
}
