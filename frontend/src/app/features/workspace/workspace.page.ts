import {
  Component,
  computed,
  effect,
  inject,
  input,
  numberAttribute,
  signal,
  untracked,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { WorkspaceService } from '../../core/api/workspace.service';
import { toProblem } from '../../core/errors/problem';
import { Workspace } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { ROLE_LABELS, atLeast } from '../../shared/util/labels';
import { BoardsTabComponent } from './boards-tab.component';
import { InvitationsTabComponent } from './invitations-tab.component';
import { MembersTabComponent } from './members-tab.component';
import { SettingsTabComponent } from './settings-tab.component';

type Tab = 'boards' | 'members' | 'invitations' | 'settings';

@Component({
  selector: 'app-workspace-page',
  imports: [
    RouterLink,
    BoardsTabComponent,
    MembersTabComponent,
    InvitationsTabComponent,
    SettingsTabComponent,
  ],
  template: `
    <div class="page">
      @if (workspace(); as current) {
        <a routerLink="/">← Accueil</a>
        <div class="page-head">
          <h1>{{ current.name }}</h1>
          <span class="badge">{{ roles[current.role] }}</span>
        </div>
        <div class="tabs" role="tablist" aria-label="Sections de l'espace">
          @for (item of tabs(); track item.id) {
            <button
              type="button"
              role="tab"
              [id]="'tab-' + item.id"
              [attr.aria-selected]="tab() === item.id"
              (click)="tab.set(item.id)"
            >
              {{ item.label }}
            </button>
          }
        </div>
        <div role="tabpanel" [attr.aria-labelledby]="'tab-' + tab()">
          @switch (tab()) {
            @case ('boards') {
              <app-boards-tab [workspace]="current" />
            }
            @case ('members') {
              <app-members-tab [workspace]="current" (changed)="load()" />
            }
            @case ('invitations') {
              <app-invitations-tab [workspace]="current" />
            }
            @case ('settings') {
              <app-settings-tab [workspace]="current" (renamed)="workspace.set($event)" />
            }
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
    .tabs {
      display: flex;
      gap: 0.25rem;
      margin-bottom: 1.5rem;
      border-bottom: 1px solid var(--border);
      overflow-x: auto;
    }
    .tabs button {
      padding: 0.6rem 0.9rem;
      border: 0;
      border-bottom: 3px solid transparent;
      background: none;
      cursor: pointer;
      color: var(--muted);
    }
    .tabs button[aria-selected='true'] {
      border-bottom-color: var(--accent);
      color: var(--text);
      font-weight: 600;
    }
  `,
})
export class WorkspacePage {
  private readonly workspaces = inject(WorkspaceService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  readonly workspaceId = input.required({ transform: numberAttribute });

  protected readonly roles = ROLE_LABELS;
  protected readonly workspace = signal<Workspace | null>(null);
  protected readonly error = signal('');
  protected readonly tab = signal<Tab>('boards');

  protected readonly tabs = computed(() => {
    const role = this.workspace()?.role;
    const tabs: { id: Tab; label: string }[] = [
      { id: 'boards', label: 'Tableaux' },
      { id: 'members', label: 'Membres' },
    ];
    if (atLeast(role, 'ADMIN')) {
      tabs.push({ id: 'invitations', label: 'Invitations' });
    }
    if (atLeast(role, 'OWNER')) {
      tabs.push({ id: 'settings', label: 'Paramètres' });
    }
    return tabs;
  });

  constructor() {
    effect(() => {
      this.workspaceId();
      untracked(() => {
        this.workspace.set(null);
        this.tab.set('boards');
        this.load();
      });
    });
  }

  protected load(): void {
    this.error.set('');
    this.workspaces.get(this.workspaceId()).subscribe({
      next: (workspace) => {
        this.workspace.set(workspace);
        // the role may just have changed, taking a tab away
        if (!this.tabs().some((tab) => tab.id === this.tab())) {
          this.tab.set('boards');
        }
      },
      error: (error: unknown) => {
        const problem = toProblem(error);
        // after leaving the workspace there is nothing left to show here
        if (problem.status === 404 && this.workspace()) {
          this.toasts.info('Vous ne faites plus partie de cet espace');
          void this.router.navigate(['/']);
          return;
        }
        this.workspace.set(null);
        this.error.set(problem.message);
      },
    });
  }
}
