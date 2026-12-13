import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { WorkspaceService } from '../../core/api/workspace.service';
import { toProblem } from '../../core/errors/problem';
import { Invitation, Role, Workspace } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { FieldComponent } from '../../shared/forms/field.component';
import { applyServerErrors, emailValidators } from '../../shared/forms/validators';
import { ROLE_LABELS } from '../../shared/util/labels';
import { PagedList } from '../../shared/util/paged-list';

@Component({
  selector: 'app-invitations-tab',
  imports: [ReactiveFormsModule, FieldComponent, DatePipe],
  template: `
    <form class="panel stack" [formGroup]="form" (ngSubmit)="invite()" novalidate>
      <app-field label="Email de la personne" type="email" [control]="form.controls.email" />
      <label class="field">
        <span>Rôle</span>
        <select formControlName="role">
          @for (role of invitable; track role) {
            <option [value]="role">{{ roles[role] }}</option>
          }
        </select>
      </label>
      <button type="submit" class="button primary" [disabled]="pending()">Créer le lien</button>
    </form>

    @if (link()) {
      <div class="panel stack link" role="status">
        <p>
          Transmettez ce lien à la personne invitée. Il est valable 7 jours et ne sera plus affiché.
        </p>
        <div class="row">
          <input class="grow" readonly aria-label="Lien d'invitation" [value]="link()" />
          <button type="button" class="button" (click)="copy()">Copier</button>
        </div>
      </div>
    }

    <h2>Invitations en attente</h2>
    <ul class="stack">
      @for (invitation of invitations.items(); track invitation.id) {
        <li class="panel row spread">
          <span>
            <strong>{{ invitation.email }}</strong>
            <span class="muted">
              · {{ roles[invitation.role] }} · expire le {{ invitation.expiresAt | date: 'd MMM' }}
            </span>
          </span>
          <button type="button" class="button small danger" (click)="cancel(invitation)">
            Annuler
          </button>
        </li>
      } @empty {
        <li class="empty">Aucune invitation en attente.</li>
      }
    </ul>
    @if (invitations.hasMore()) {
      <button type="button" class="button" (click)="invitations.loadMore()">Charger plus</button>
    }
  `,
  styles: `
    .link {
      margin-top: 1rem;
      border-color: var(--success);
    }
    .link p {
      margin: 0;
    }
    .grow {
      flex: 1;
      min-width: 12rem;
    }
    h2 {
      font-size: 1.1rem;
      margin-top: 2rem;
    }
    ul {
      list-style: none;
      padding: 0;
    }
  `,
})
export class InvitationsTabComponent implements OnInit {
  private readonly workspaceService = inject(WorkspaceService);
  private readonly toasts = inject(ToastService);

  readonly workspace = input.required<Workspace>();

  protected readonly roles = ROLE_LABELS;
  protected readonly invitable: Role[] = ['MEMBER', 'ADMIN', 'VIEWER'];
  protected readonly pending = signal(false);
  protected readonly link = signal('');
  protected readonly invitations = new PagedList<Invitation>(
    (page) => this.workspaceService.invitations(this.workspace().id, page),
    (error) => this.toasts.failure(error),
  );
  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', emailValidators],
    role: ['MEMBER' as Role],
  });

  ngOnInit(): void {
    this.invitations.reload();
  }

  protected invite(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, role } = this.form.getRawValue();
    this.pending.set(true);
    this.workspaceService.invite(this.workspace().id, email, role).subscribe({
      next: ({ token }) => {
        this.pending.set(false);
        this.link.set(`${location.origin}/invitations/${token}`);
        this.form.reset();
        this.invitations.reload();
      },
      error: (error: unknown) => {
        this.pending.set(false);
        if (!applyServerErrors(this.form, toProblem(error))) {
          this.toasts.failure(error);
        }
      },
    });
  }

  protected copy(): void {
    navigator.clipboard.writeText(this.link()).then(
      () => this.toasts.success('Lien copié'),
      () => this.toasts.error('Copie impossible : sélectionnez le lien'),
    );
  }

  protected cancel(invitation: Invitation): void {
    this.workspaceService.cancelInvitation(this.workspace().id, invitation.id).subscribe({
      next: () => this.invitations.reload(),
      error: (error: unknown) => this.toasts.failure(error),
    });
  }
}
