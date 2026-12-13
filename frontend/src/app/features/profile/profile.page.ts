import { Component, inject } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { ProfileService } from '../../core/api/profile.service';
import { AuthService } from '../../core/auth/auth.service';
import { toProblem } from '../../core/errors/problem';
import { ToastService } from '../../core/toast/toast.service';
import { FieldComponent } from '../../shared/forms/field.component';
import {
  applyServerErrors,
  passwordValidators,
  usernameValidators,
} from '../../shared/forms/validators';

@Component({
  selector: 'app-profile-page',
  imports: [ReactiveFormsModule, FieldComponent],
  template: `
    <div class="page narrow stack">
      <h1>Mon profil</h1>
      <p class="muted">{{ auth.user()?.email }}</p>

      <form class="panel stack" [formGroup]="profile" (ngSubmit)="rename()">
        <app-field
          label="Nom d'utilisateur"
          autocomplete="username"
          patternMessage="3 à 30 lettres, chiffres, points, tirets ou soulignés"
          [control]="profile.controls.username"
        />
        <button type="submit" class="button primary">Enregistrer</button>
      </form>

      <form class="panel stack" [formGroup]="password" (ngSubmit)="changePassword()">
        <h2>Changer de mot de passe</h2>
        <app-field
          label="Mot de passe actuel"
          type="password"
          autocomplete="current-password"
          [control]="password.controls.currentPassword"
        />
        <app-field
          label="Nouveau mot de passe"
          type="password"
          autocomplete="new-password"
          hint="Toutes vos sessions seront fermées"
          [control]="password.controls.newPassword"
        />
        <button type="submit" class="button">Changer le mot de passe</button>
      </form>

      <form class="panel stack" [formGroup]="removal" (ngSubmit)="deleteAccount()">
        <h2>Supprimer mon compte</h2>
        <app-field
          label="Confirmez avec votre mot de passe"
          type="password"
          autocomplete="current-password"
          [control]="removal.controls.password"
        />
        <button type="submit" class="button danger">Supprimer mon compte</button>
      </form>
    </div>
  `,
  styles: `
    .narrow {
      max-width: 32rem;
    }
    h2,
    p {
      margin: 0;
    }
    h2 {
      font-size: 1.1rem;
    }
  `,
})
export class ProfilePage {
  protected readonly auth = inject(AuthService);
  private readonly profiles = inject(ProfileService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  private readonly builder = inject(FormBuilder).nonNullable;
  protected readonly profile = this.builder.group({
    username: [this.auth.user()?.username ?? '', usernameValidators],
  });
  protected readonly password = this.builder.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', passwordValidators],
  });
  protected readonly removal = this.builder.group({ password: ['', Validators.required] });

  protected rename(): void {
    const { username } = this.profile.getRawValue();
    this.submit(this.profile, this.profiles.rename(username), (user) => {
      this.auth.updateUser(user);
      this.toasts.success('Profil enregistré');
    });
  }

  protected changePassword(): void {
    const { currentPassword, newPassword } = this.password.getRawValue();
    this.submit(this.password, this.profiles.changePassword(currentPassword, newPassword), () => {
      this.signOut('Mot de passe modifié : reconnectez-vous');
    });
  }

  protected deleteAccount(): void {
    if (this.removal.valid && !confirm('Supprimer définitivement votre compte ?')) {
      return;
    }
    const { password } = this.removal.getRawValue();
    this.submit(this.removal, this.profiles.deleteAccount(password), () => {
      this.signOut('Compte supprimé');
    });
  }

  private submit<T>(form: FormGroup, request: Observable<T>, done: (result: T) => void): void {
    if (form.invalid) {
      form.markAllAsTouched();
      return;
    }
    request.subscribe({
      next: done,
      error: (error: unknown) => {
        if (!applyServerErrors(form, toProblem(error))) {
          this.toasts.failure(error);
        }
      },
    });
  }

  private signOut(message: string): void {
    this.auth.clear();
    this.toasts.success(message);
    void this.router.navigate(['/connexion']);
  }
}
