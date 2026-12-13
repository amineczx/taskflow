import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { WorkspaceService } from '../../core/api/workspace.service';
import { AuthService } from '../../core/auth/auth.service';
import { toProblem } from '../../core/errors/problem';
import { InvitationPreview } from '../../core/models';
import { ROLE_LABELS } from '../../shared/util/labels';

@Component({
  selector: 'app-invitation-page',
  imports: [RouterLink, DatePipe],
  template: `
    <div class="page narrow">
      @if (preview(); as invitation) {
        <div class="panel stack">
          <h1>Rejoindre « {{ invitation.workspaceName }} »</h1>
          <p>
            Invitation pour <strong>{{ invitation.email }}</strong> en tant que
            {{ roles[invitation.role] }}, valable jusqu'au
            {{ invitation.expiresAt | date: 'd MMMM' }}.
          </p>
          @if (error()) {
            <p class="form-error" role="alert">{{ error() }}</p>
          }
          @if (!auth.isAuthenticated()) {
            <p>Connectez-vous avec cette adresse, ou créez votre compte.</p>
            <div class="row">
              <a class="button primary" routerLink="/connexion" [queryParams]="returnParams()">
                Se connecter
              </a>
              <a class="button" routerLink="/inscription" [queryParams]="returnParams()">
                Créer un compte
              </a>
            </div>
          } @else if (otherAccount()) {
            <p class="form-error">
              Vous êtes connecté avec {{ auth.user()?.email }}. Déconnectez-vous puis revenez avec
              l'adresse invitée.
            </p>
          } @else {
            <button type="button" class="button primary" [disabled]="pending()" (click)="accept()">
              Accepter l'invitation
            </button>
          }
        </div>
      } @else if (error()) {
        <div class="empty">
          <p>{{ error() }}</p>
          <a class="button" routerLink="/">Retour à l'accueil</a>
        </div>
      } @else {
        <span class="spinner" role="progressbar" aria-label="Chargement"></span>
      }
    </div>
  `,
  styles: `
    .narrow {
      max-width: 32rem;
    }
    p {
      margin: 0;
    }
  `,
})
export class InvitationPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly workspaces = inject(WorkspaceService);
  private readonly router = inject(Router);

  readonly token = input.required<string>();

  protected readonly roles = ROLE_LABELS;
  protected readonly preview = signal<InvitationPreview | null>(null);
  protected readonly error = signal('');
  protected readonly pending = signal(false);
  protected readonly returnParams = computed(() => ({ retour: `/invitations/${this.token()}` }));
  protected readonly otherAccount = computed(
    () => this.auth.user()?.email.toLowerCase() !== this.preview()?.email.toLowerCase(),
  );

  ngOnInit(): void {
    this.workspaces.previewInvitation(this.token()).subscribe({
      next: (preview) => this.preview.set(preview),
      error: (error: unknown) => this.error.set(toProblem(error).message),
    });
  }

  protected accept(): void {
    this.pending.set(true);
    this.workspaces.acceptInvitation(this.token()).subscribe({
      next: ({ workspaceId }) => void this.router.navigate(['/espaces', workspaceId]),
      error: (error: unknown) => {
        this.pending.set(false);
        this.error.set(toProblem(error).message);
      },
    });
  }
}
