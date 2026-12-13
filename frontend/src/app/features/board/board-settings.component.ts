import { Component, inject, output, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { BoardService } from '../../core/api/board.service';
import { toProblem } from '../../core/errors/problem';
import { Label } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { DialogComponent } from '../../shared/components/dialog.component';
import { BOARD_COLORS } from '../../shared/util/labels';
import { BoardStore } from './board.store';

@Component({
  selector: 'app-board-settings',
  imports: [DialogComponent, ReactiveFormsModule],
  template: `
    <app-dialog title="Réglages du tableau" (closed)="closed.emit()">
      @if (store.board(); as data) {
        <div class="stack">
          @if (!data.board.archived) {
            <form class="stack" [formGroup]="form" (ngSubmit)="save()">
              <label class="field">
                <span>Titre</span>
                <input formControlName="title" maxlength="120" />
              </label>
              <label class="field">
                <span>Couleur</span>
                <select formControlName="color">
                  @for (color of colors; track color) {
                    <option [value]="color">{{ color }}</option>
                  }
                </select>
              </label>
              <button type="submit" class="button primary">Enregistrer</button>
            </form>

            <section class="stack">
              <h3>Étiquettes</h3>
              <ul>
                @for (label of data.labels; track label.id) {
                  <li class="row spread">
                    <span class="chip" [style.background]="label.color">{{ label.name }}</span>
                    <button type="button" class="button small danger" (click)="removeLabel(label)">
                      Supprimer
                    </button>
                  </li>
                }
              </ul>
              <form class="row" (submit)="addLabel($event, name, color.value)">
                <input
                  #name
                  class="grow"
                  aria-label="Nom de l'étiquette"
                  placeholder="Nouvelle étiquette"
                  maxlength="40"
                />
                <input #color type="color" aria-label="Couleur de l'étiquette" value="#2563eb" />
                <button type="submit" class="button small">Ajouter</button>
              </form>
            </section>
          }

          <section class="row">
            <button type="button" class="button" (click)="setArchived(!data.board.archived)">
              {{ data.board.archived ? 'Restaurer le tableau' : 'Archiver le tableau' }}
            </button>
            <button type="button" class="button danger" (click)="remove()">Supprimer</button>
          </section>
        </div>
      }
    </app-dialog>
  `,
  styles: `
    h3 {
      margin: 0;
      font-size: 1rem;
    }
    ul {
      list-style: none;
      margin: 0;
      padding: 0;
    }
    li {
      margin-bottom: 0.4rem;
    }
    .chip {
      padding: 0.1rem 0.6rem;
      border-radius: 999px;
      color: #fff;
      font-weight: 700;
      text-shadow: 0 1px 2px rgb(0 0 0 / 50%);
    }
    .grow {
      flex: 1;
      width: auto;
    }
    input[type='color'] {
      width: 3rem;
      height: 2.2rem;
      padding: 0.15rem;
    }
  `,
})
export class BoardSettingsComponent implements OnInit {
  protected readonly store = inject(BoardStore);
  private readonly boards = inject(BoardService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  readonly closed = output<void>();

  protected readonly colors = BOARD_COLORS;
  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: [''],
    color: [BOARD_COLORS[0]],
  });

  ngOnInit(): void {
    const board = this.store.board()!.board;
    this.form.setValue({ title: board.title, color: board.color });
  }

  protected save(): void {
    const { title, color } = this.form.getRawValue();
    this.store.run(this.boards.update(this.boardId(), title, color), () =>
      this.toasts.success('Tableau enregistré'),
    );
  }

  protected setArchived(archived: boolean): void {
    this.store.run(this.boards.setArchived(this.boardId(), archived));
  }

  protected remove(): void {
    const board = this.store.board()!.board;
    if (!confirm(`Supprimer définitivement « ${board.title} » et toutes ses cartes ?`)) {
      return;
    }
    this.boards.delete(board.id).subscribe({
      next: () => void this.router.navigate(['/espaces', board.workspaceId]),
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected addLabel(event: Event, name: HTMLInputElement, color: string): void {
    event.preventDefault();
    if (!name.value.trim()) {
      return;
    }
    this.boards.createLabel(this.boardId(), name.value.trim(), color).subscribe({
      next: () => {
        name.value = '';
        this.store.reload();
      },
      error: (error: unknown) => {
        const problem = toProblem(error);
        this.toasts.error(problem.fieldErrors['name'] ?? problem.message);
      },
    });
  }

  protected removeLabel(label: Label): void {
    this.store.run(this.boards.deleteLabel(label.id));
  }

  private boardId(): number {
    return this.store.board()!.board.id;
  }
}
