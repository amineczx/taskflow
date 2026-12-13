import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { BoardService } from '../../core/api/board.service';
import { WorkspaceService } from '../../core/api/workspace.service';
import { toProblem } from '../../core/errors/problem';
import { Board } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { BoardTileComponent } from '../../shared/components/board-tile.component';
import { DialogComponent } from '../../shared/components/dialog.component';
import { FieldComponent } from '../../shared/forms/field.component';
import { applyServerErrors, notBlank } from '../../shared/forms/validators';
import { ROLE_LABELS } from '../../shared/util/labels';
import { PagedList } from '../../shared/util/paged-list';

@Component({
  selector: 'app-home-page',
  imports: [ReactiveFormsModule, RouterLink, BoardTileComponent, DialogComponent, FieldComponent],
  template: `
    <div class="page">
      <section aria-labelledby="recent-title">
        <div class="page-head">
          <h1 id="recent-title">Tableaux récents</h1>
        </div>
        @if (recent(); as boards) {
          @if (boards.length) {
            <div class="grid">
              @for (board of boards; track board.id) {
                <app-board-tile [board]="board" />
              }
            </div>
          } @else {
            <p class="empty">Aucun tableau pour l'instant : créez-en un dans un de vos espaces.</p>
          }
        } @else {
          <span class="spinner" role="progressbar" aria-label="Chargement"></span>
        }
      </section>

      <section aria-labelledby="workspaces-title">
        <div class="page-head spaced">
          <h2 id="workspaces-title">Mes espaces</h2>
          <button type="button" class="button primary" (click)="creating.set(true)">
            Nouvel espace
          </button>
        </div>
        @if (workspaces.loading() && !workspaces.items().length) {
          <span class="spinner" role="progressbar" aria-label="Chargement"></span>
        } @else {
          <div class="grid">
            @for (workspace of workspaces.items(); track workspace.id) {
              <a class="panel workspace" [routerLink]="['/espaces', workspace.id]">
                <strong>{{ workspace.name }}</strong>
                <span class="row">
                  <span class="badge">{{ roles[workspace.role] }}</span>
                  <span class="muted">
                    {{ workspace.memberCount }}
                    {{ workspace.memberCount > 1 ? 'membres' : 'membre' }}
                  </span>
                </span>
              </a>
            } @empty {
              <p class="empty">Créez un espace pour commencer à organiser vos tâches.</p>
            }
          </div>
          @if (workspaces.hasMore()) {
            <button type="button" class="button more" (click)="workspaces.loadMore()">
              Charger plus
            </button>
          }
        }
      </section>
    </div>

    @if (creating()) {
      <app-dialog title="Nouvel espace" (closed)="creating.set(false)">
        <form class="stack" [formGroup]="form" (ngSubmit)="create()">
          <app-field label="Nom de l'espace" [control]="form.controls.name" />
          <button type="submit" class="button primary" [disabled]="pending()">Créer</button>
        </form>
      </app-dialog>
    }
  `,
  styles: `
    h2 {
      margin: 0;
      font-size: 1.25rem;
    }
    .spaced {
      margin-top: 2.5rem;
    }
    .workspace {
      display: grid;
      gap: 0.5rem;
      color: var(--text);
      text-decoration: none;
      overflow-wrap: anywhere;
    }
    .workspace:hover {
      border-color: var(--accent);
    }
    .more {
      margin-top: 1rem;
    }
  `,
})
export class HomePage {
  private readonly boardService = inject(BoardService);
  private readonly workspaceService = inject(WorkspaceService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  protected readonly roles = ROLE_LABELS;
  protected readonly recent = signal<Board[] | null>(null);
  protected readonly workspaces = new PagedList(
    (page) => this.workspaceService.list(page),
    (error) => this.toasts.failure(error),
  );
  protected readonly creating = signal(false);
  protected readonly pending = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({ name: ['', notBlank] });

  constructor() {
    this.workspaces.reload();
    this.boardService.recent().subscribe({
      next: (page) => this.recent.set(page.content),
      error: (error: unknown) => {
        this.recent.set([]);
        this.toasts.failure(error);
      },
    });
  }

  protected create(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.pending.set(true);
    this.workspaceService.create(this.form.getRawValue().name).subscribe({
      next: (workspace) => void this.router.navigate(['/espaces', workspace.id]),
      error: (error: unknown) => {
        this.pending.set(false);
        if (!applyServerErrors(this.form, toProblem(error))) {
          this.toasts.failure(error);
        }
      },
    });
  }
}
