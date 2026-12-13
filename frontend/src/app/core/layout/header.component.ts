import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AvatarComponent } from '../../shared/components/avatar.component';
import { AuthService } from '../auth/auth.service';
import { ThemeService } from '../theme/theme.service';
import { NotificationBellComponent } from './notification-bell.component';

@Component({
  selector: 'app-header',
  imports: [RouterLink, AvatarComponent, NotificationBellComponent],
  template: `
    <header>
      <a class="brand" routerLink="/">
        <img src="favicon.svg" alt="" width="28" height="28" />
        TaskFlow
      </a>
      <nav aria-label="Navigation principale">
        <button
          type="button"
          class="icon-button"
          [attr.aria-label]="
            theme.theme() === 'dark' ? 'Passer au thème clair' : 'Passer au thème sombre'
          "
          (click)="theme.toggle()"
        >
          {{ theme.theme() === 'dark' ? '☀' : '☾' }}
        </button>
        @if (auth.user(); as user) {
          <app-notification-bell />
          <a class="profile" routerLink="/profil">
            <app-avatar [name]="user.username" />
            <span class="username">{{ user.username }}</span>
          </a>
          <button type="button" class="button small" (click)="signOut()">Déconnexion</button>
        } @else {
          <a class="button small" routerLink="/connexion">Connexion</a>
        }
      </nav>
    </header>
  `,
  styles: `
    header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
      padding: 0.6rem 1rem;
      border-bottom: 1px solid var(--border);
      background: var(--surface);
    }
    .brand,
    .profile,
    nav {
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .brand,
    .profile {
      color: var(--text);
      text-decoration: none;
      font-weight: 700;
    }
    .profile {
      font-weight: 500;
    }
    @media (max-width: 36rem) {
      .username {
        display: none;
      }
    }
  `,
})
export class HeaderComponent {
  protected readonly auth = inject(AuthService);
  protected readonly theme = inject(ThemeService);
  private readonly router = inject(Router);

  protected signOut(): void {
    // the local session is gone even if the server cannot be reached
    this.auth.logout().subscribe({ error: () => undefined });
    void this.router.navigate(['/connexion']);
  }
}
