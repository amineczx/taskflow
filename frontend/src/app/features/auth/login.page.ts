import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { toProblem } from '../../core/errors/problem';
import { User } from '../../core/models';
import { FieldComponent } from '../../shared/forms/field.component';
import { safeReturnUrl } from './return-url';

const DEMO = { email: 'demo@taskflow.dev', password: 'demo1234' };

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink, FieldComponent],
  styleUrl: './auth.styles.scss',
  template: `
    <h1>Connexion</h1>
    <div class="panel stack">
      <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        @if (error()) {
          <p class="form-error" role="alert">{{ error() }}</p>
        }
        <app-field
          label="Email"
          type="email"
          autocomplete="email"
          [control]="form.controls.email"
        />
        <app-field
          label="Mot de passe"
          type="password"
          autocomplete="current-password"
          [control]="form.controls.password"
        />
        <button type="submit" class="button primary" [disabled]="pending()">Se connecter</button>
      </form>
      <p class="divider">ou</p>
      <button type="button" class="button" [disabled]="pending()" (click)="tryDemo()">
        Essayer le compte de démo
      </button>
    </div>
    <p class="switch">
      Pas encore de compte ?
      <a routerLink="/inscription" [queryParams]="{ retour: retour() }">Créer un compte</a>
    </p>
  `,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly retour = input<string>();

  protected readonly pending = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', Validators.required],
    password: ['', Validators.required],
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.open(this.auth.login(email, password));
  }

  protected tryDemo(): void {
    this.open(this.auth.login(DEMO.email, DEMO.password));
  }

  private open(session: Observable<User>): void {
    this.pending.set(true);
    this.error.set('');
    session.subscribe({
      next: () => void this.router.navigateByUrl(safeReturnUrl(this.retour())),
      error: (error: unknown) => {
        this.pending.set(false);
        this.error.set(toProblem(error).message);
      },
    });
  }
}
