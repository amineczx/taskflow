import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { toProblem } from '../../core/errors/problem';
import { FieldComponent } from '../../shared/forms/field.component';
import {
  applyServerErrors,
  emailValidators,
  passwordValidators,
  usernameValidators,
} from '../../shared/forms/validators';
import { safeReturnUrl } from './return-url';

@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink, FieldComponent],
  styleUrl: './auth.styles.scss',
  template: `
    <h1>Créer un compte</h1>
    <form class="panel stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
      @if (error()) {
        <p class="form-error" role="alert">{{ error() }}</p>
      }
      <app-field label="Email" type="email" autocomplete="email" [control]="form.controls.email" />
      <app-field
        label="Nom d'utilisateur"
        autocomplete="username"
        hint="Il sert à vous mentionner : @nom"
        patternMessage="3 à 30 lettres, chiffres, points, tirets ou soulignés"
        [control]="form.controls.username"
      />
      <app-field
        label="Mot de passe"
        type="password"
        autocomplete="new-password"
        hint="8 caractères au moins, avec une lettre et un chiffre"
        [control]="form.controls.password"
      />
      <button type="submit" class="button primary" [disabled]="pending()">Créer mon compte</button>
    </form>
    <p class="switch">
      Déjà inscrit ?
      <a routerLink="/connexion" [queryParams]="{ retour: retour() }">Se connecter</a>
    </p>
  `,
})
export class RegisterPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly retour = input<string>();

  protected readonly pending = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', emailValidators],
    username: ['', usernameValidators],
    password: ['', passwordValidators],
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, username, password } = this.form.getRawValue();
    this.pending.set(true);
    this.error.set('');
    this.auth.register(email, username, password).subscribe({
      next: () => void this.router.navigateByUrl(safeReturnUrl(this.retour())),
      error: (error: unknown) => {
        this.pending.set(false);
        const problem = toProblem(error);
        if (!applyServerErrors(this.form, problem)) {
          this.error.set(problem.message);
        }
      },
    });
  }
}
