import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, output } from '@angular/core';
import { Router } from '@angular/router';
import { WorkspaceService } from '../../core/api/workspace.service';
import { AuthService } from '../../core/auth/auth.service';
import { Member, Role, Workspace } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { AvatarComponent } from '../../shared/components/avatar.component';
import { ROLE_LABELS } from '../../shared/util/labels';
import { PagedList } from '../../shared/util/paged-list';

@Component({
  selector: 'app-members-tab',
  imports: [AvatarComponent, DatePipe],
  template: `
    <ul class="stack">
      @for (member of members.items(); track member.userId) {
        <li class="panel row spread">
          <span class="row">
            <app-avatar [name]="member.username" />
            <span>
              <strong>{{ member.username }}</strong>
              <span class="muted small">
                {{ member.email }} · depuis le {{ member.joinedAt | date: 'd MMM y' }}
              </span>
            </span>
          </span>
          <span class="row">
            @if (isOwner()) {
              <select
                [attr.aria-label]="'Rôle de ' + member.username"
                (change)="changeRole(member, $event)"
              >
                @for (role of roleList; track role) {
                  <option [value]="role" [selected]="role === member.role">
                    {{ roles[role] }}
                  </option>
                }
              </select>
            } @else {
              <span class="badge">{{ roles[member.role] }}</span>
            }
            @if (member.userId === myId()) {
              <button type="button" class="button small danger" (click)="leave(member)">
                Quitter
              </button>
            } @else if (isOwner()) {
              <button type="button" class="button small danger" (click)="remove(member)">
                Retirer
              </button>
            }
          </span>
        </li>
      }
    </ul>
    @if (members.loading()) {
      <span class="spinner" role="progressbar" aria-label="Chargement"></span>
    }
    @if (members.hasMore()) {
      <button type="button" class="button" (click)="members.loadMore()">Charger plus</button>
    }
  `,
  styles: `
    ul {
      list-style: none;
      margin: 0 0 1rem;
      padding: 0;
    }
    .small {
      display: block;
      font-size: 0.8rem;
      overflow-wrap: anywhere;
    }
    select {
      width: auto;
    }
  `,
})
export class MembersTabComponent implements OnInit {
  private readonly workspaceService = inject(WorkspaceService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly workspace = input.required<Workspace>();
  /** The membership changed: the caller's role or the member count may differ. */
  readonly changed = output<void>();

  protected readonly roles = ROLE_LABELS;
  protected readonly roleList: Role[] = ['OWNER', 'ADMIN', 'MEMBER', 'VIEWER'];
  protected readonly myId = computed(() => this.auth.user()?.id);
  protected readonly isOwner = computed(() => this.workspace().role === 'OWNER');
  protected readonly members = new PagedList<Member>(
    (page) => this.workspaceService.members(this.workspace().id, page),
    (error) => this.toasts.failure(error),
  );

  ngOnInit(): void {
    this.members.reload();
  }

  protected changeRole(member: Member, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const role = select.value as Role;
    this.workspaceService.changeRole(this.workspace().id, member.userId, role).subscribe({
      next: () => {
        this.toasts.success('Rôle mis à jour');
        this.members.reload();
        this.changed.emit();
      },
      error: (error: unknown) => {
        // show the role the server still has
        select.value = member.role;
        this.toasts.failure(error);
      },
    });
  }

  protected remove(member: Member): void {
    if (!confirm(`Retirer ${member.username} de l'espace ?`)) {
      return;
    }
    this.workspaceService.removeMember(this.workspace().id, member.userId).subscribe({
      next: () => {
        this.members.reload();
        this.changed.emit();
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected leave(member: Member): void {
    if (!confirm(`Quitter l'espace « ${this.workspace().name} » ?`)) {
      return;
    }
    this.workspaceService.removeMember(this.workspace().id, member.userId).subscribe({
      next: () => {
        this.toasts.success("Vous avez quitté l'espace");
        void this.router.navigate(['/']);
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }
}
