import { Component, computed, inject, input, signal, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { BoardService } from '../../core/api/board.service';
import { toProblem } from '../../core/errors/problem';
import { Board, Workspace } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { BoardTileComponent } from '../../shared/components/board-tile.component';
import { DialogComponent } from '../../shared/components/dialog.component';
import { FieldComponent } from '../../shared/forms/field.component';
import { applyServerErrors, notBlank } from '../../shared/forms/validators';
import { BOARD_COLORS, atLeast } from '../../shared/util/labels';
import { PagedList } from '../../shared/util/paged-list';

@Component({
  selector: 'app-boards-tab',
  imports: [ReactiveFormsModule, BoardTileComponent, DialogComponent, FieldComponent],
  template: `
    <div class="row spread toolbar">
      <label class="row">
        <input type="checkbox" [checked]="archived()" (change)="toggleArchived()" />
        Tableaux archivés
      </label>
      @if (canManage()) {
        <button type="button" class="button primary" (click)="creating.set(true)">
          Nouveau tableau
        </button>
      }
    </div>

    @if (boards.loading() && !boards.items().length) {
      <span class="spinner" role="progressbar" aria-label="Chargement"></span>
    } @else {
      <div class="grid">
        @for (board of boards.items(); track board.id) {
          <app-board-tile [board]="board" />
        } @empty {
          <p class="empty">
            {{
              archived()
                ? 'Aucun tableau archivé.'
                : "Aucun tableau dans cet espace pour l'instant."
            }}
          </p>
        }
      </div>
      @if (boards.hasMore()) {
        <button type="button" class="button" (click)="boards.loadMore()">Charger plus</button>
      }
    }

    @if (creating()) {
      <app-dialog title="Nouveau tableau" (closed)="creating.set(false)">
        <form class="stack" [formGroup]="form" (ngSubmit)="create()">
          <app-field label="Titre du tableau" [control]="form.controls.title" />
          <fieldset>
            <legend>Couleur</legend>
            <div class="row">
              @for (color of colors; track color) {
                <label class="swatch" [style.background]="color">
                  <input type="radio" formControlName="color" [value]="color" />
                  <span class="sr-only">{{ color }}</span>
                </label>
              }
            </div>
          </fieldset>
          <button type="submit" class="button primary" [disabled]="pending()">Créer</button>
        </form>
      </app-dialog>
    }
  `,
  styles: `
    .toolbar {
      margin-bottom: 1rem;
    }
    fieldset {
      border: 0;
      margin: 0;
      padding: 0;
    }
    legend {
      font-weight: 600;
      font-size: 0.9rem;
      margin-bottom: 0.4rem;
    }
    .swatch {
      position: relative;
      width: 2rem;
      height: 2rem;
      border-radius: 50%;
      cursor: pointer;
    }
    .swatch input {
      position: absolute;
      inset: 0;
      width: 100%;
      margin: 0;
      opacity: 0;
      cursor: pointer;
    }
    .swatch:has(:checked) {
      box-shadow:
        0 0 0 3px var(--surface),
        0 0 0 5px var(--text);
    }
    .swatch:has(:focus-visible) {
      outline: 2px solid var(--accent);
      outline-offset: 6px;
    }
  `,
})
export class BoardsTabComponent implements OnInit {
  private readonly boardService = inject(BoardService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  readonly workspace = input.required<Workspace>();

  protected readonly colors = BOARD_COLORS;
  protected readonly archived = signal(false);
  protected readonly creating = signal(false);
  protected readonly pending = signal(false);
  protected readonly canManage = computed(() => atLeast(this.workspace().role, 'ADMIN'));
  protected readonly boards = new PagedList<Board>(
    (page) => this.boardService.ofWorkspace(this.workspace().id, this.archived(), page),
    (error) => this.toasts.failure(error),
  );
  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', notBlank],
    color: [BOARD_COLORS[0]],
  });

  ngOnInit(): void {
    this.boards.reload();
  }

  protected toggleArchived(): void {
    this.archived.update((value) => !value);
    this.boards.items.set([]);
    this.boards.reload();
  }

  protected create(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { title, color } = this.form.getRawValue();
    this.pending.set(true);
    this.boardService.create(this.workspace().id, title, color).subscribe({
      next: (board) => void this.router.navigate(['/tableaux', board.id]),
      error: (error: unknown) => {
        this.pending.set(false);
        if (!applyServerErrors(this.form, toProblem(error))) {
          this.toasts.failure(error);
        }
      },
    });
  }
}
