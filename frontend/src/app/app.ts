import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { HeaderComponent } from './core/layout/header.component';
import { ThemeService } from './core/theme/theme.service';
import { ToastsComponent } from './core/toast/toasts.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, HeaderComponent, ToastsComponent],
  template: `
    <a class="button skip-link" href="#contenu" (click)="skip($event, main)">Aller au contenu</a>
    <app-header />
    <main #main id="contenu" tabindex="-1">
      <router-outlet />
    </main>
    <app-toasts />
  `,
  styles: `
    main:focus {
      outline: none;
    }
  `,
})
export class App {
  // created at start so that the stored theme applies before any page is shown
  protected readonly theme = inject(ThemeService);
  protected readonly auth = inject(AuthService);

  protected skip(event: Event, main: HTMLElement): void {
    // with <base href="/">, a bare anchor would navigate to the home page
    event.preventDefault();
    main.focus();
  }
}
