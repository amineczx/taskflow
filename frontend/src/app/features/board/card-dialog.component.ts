import { DatePipe, formatDate } from '@angular/common';
import {
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  output,
  signal,
  OnInit,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Observable, filter } from 'rxjs';
import { CardService } from '../../core/api/card.service';
import { toProblem } from '../../core/errors/problem';
import { Activity, CardDetail, ChecklistItem, Label } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { DialogComponent } from '../../shared/components/dialog.component';
import { notBlank } from '../../shared/forms/validators';
import { describeActivity } from '../../shared/util/activity-text';
import { PagedList } from '../../shared/util/paged-list';
import { BoardStore } from './board.store';
import { CommentListComponent } from './comment-list.component';

/** The format of a datetime-local input, in the time zone of the browser. */
function toLocalInput(iso: string | undefined): string {
  return iso ? formatDate(iso, "yyyy-MM-dd'T'HH:mm", 'en-US') : '';
}

@Component({
  selector: 'app-card-dialog',
  imports: [DialogComponent, ReactiveFormsModule, DatePipe, CommentListComponent],
  templateUrl: './card-dialog.component.html',
  styleUrl: './card-dialog.component.scss',
})
export class CardDialogComponent implements OnInit {
  protected readonly store = inject(BoardStore);
  private readonly cards = inject(CardService);
  private readonly toasts = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  readonly cardId = input.required<number>();
  readonly closed = output<void>();

  protected readonly card = signal<CardDetail | null>(null);
  protected readonly error = signal('');
  /** Explains why what is on screen is not what the user typed, or is about to be outdated. */
  protected readonly notice = signal('');
  protected readonly saving = signal(false);
  protected readonly showHistory = signal(false);
  protected readonly describe = describeActivity;

  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', notBlank],
    description: [''],
    assigneeId: [''],
    dueDate: [''],
  });

  protected readonly history = new PagedList<Activity>(
    (page) => this.cards.activities(this.cardId(), page),
    (error) => this.toasts.failure(error),
  );

  protected readonly progress = computed(() => {
    const items = this.card()?.checklist ?? [];
    const done = items.filter((item) => item.done).length;
    return { done, total: items.length, percent: items.length ? (100 * done) / items.length : 0 };
  });

  ngOnInit(): void {
    this.load();
    this.store.changes
      .pipe(
        filter((message) => message.cardId === this.cardId() || message.type.startsWith('CARD_')),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((message) => {
        if (message.type === 'CARD_DELETED' && message.payload['cardId'] === this.cardId()) {
          this.toasts.info('Cette carte a été supprimée');
          this.closed.emit();
        } else if (message.cardId === this.cardId()) {
          this.refresh();
        }
      });
  }

  protected save(): void {
    const card = this.card();
    if (!card || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { title, description, assigneeId, dueDate } = this.form.getRawValue();
    this.saving.set(true);
    this.cards
      .update(card.id, {
        title,
        description: description.trim() ? description : null,
        assigneeId: Number(assigneeId) || null,
        dueDate: dueDate ? new Date(dueDate).toISOString() : null,
        version: card.version,
      })
      .subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.notice.set('');
          this.show(updated);
          this.toasts.success('Carte enregistrée');
          this.store.reload();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          const problem = toProblem(error);
          if (problem.status === 409 && problem.current) {
            this.show(problem.current as CardDetail);
            this.notice.set(
              "Cette carte a été modifiée par quelqu'un d'autre. Elle a été rechargée : " +
                'vérifiez son contenu puis réappliquez vos changements.',
            );
            this.store.reload();
          } else {
            this.toasts.error(Object.values(problem.fieldErrors)[0] ?? problem.message);
          }
        },
      });
  }

  protected toggleLabel(label: Label, event: Event): void {
    const present = (event.target as HTMLInputElement).checked;
    this.change(this.cards.setLabel(this.cardId(), label.id, present));
  }

  protected addItem(event: Event, input: HTMLInputElement): void {
    event.preventDefault();
    const text = input.value.trim();
    if (text) {
      input.value = '';
      this.change(this.cards.addChecklistItem(this.cardId(), text));
    }
  }

  protected toggleItem(item: ChecklistItem): void {
    this.change(this.cards.setChecklistItemDone(item.id, !item.done));
  }

  protected removeItem(item: ChecklistItem): void {
    this.change(this.cards.removeChecklistItem(item.id));
  }

  protected archive(archived: boolean): void {
    this.change(this.cards.setArchived(this.cardId(), archived));
  }

  protected remove(): void {
    if (!confirm('Supprimer définitivement cette carte ?')) {
      return;
    }
    this.cards.delete(this.cardId()).subscribe({
      next: () => {
        this.store.reload();
        this.closed.emit();
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected toggleHistory(): void {
    this.showHistory.update((shown) => !shown);
    if (this.showHistory()) {
      this.history.reload();
    }
  }

  /** A change that applies at once, outside of the form. */
  private change(request: Observable<unknown>): void {
    request.subscribe({
      next: () => {
        this.refresh();
        this.store.reload();
      },
      error: (error: unknown) => {
        this.toasts.failure(error);
        this.refresh();
      },
    });
  }

  private load(): void {
    this.cards.get(this.cardId()).subscribe({
      next: (card) => this.show(card),
      error: (error: unknown) => this.error.set(toProblem(error).message),
    });
  }

  /** Takes the new state, without discarding what is being typed. */
  private refresh(): void {
    this.cards.get(this.cardId()).subscribe({
      next: (card) => {
        const known = this.card();
        if (!this.form.dirty) {
          this.show(card);
          return;
        }
        // the form keeps the version it was filled from: saving over a newer one gives a 409
        this.card.set({ ...card, version: known?.version ?? card.version });
        if (known && card.version !== known.version) {
          this.notice.set("Quelqu'un d'autre vient de modifier cette carte.");
        }
      },
      error: (error: unknown) => this.error.set(toProblem(error).message),
    });
    if (this.showHistory()) {
      this.history.reload();
    }
  }

  private show(card: CardDetail): void {
    this.card.set(card);
    this.form.reset({
      title: card.title,
      description: card.description ?? '',
      assigneeId: card.assignee ? String(card.assignee.id) : '',
      dueDate: toLocalInput(card.dueDate),
    });
    if (this.store.canEditCards() && !card.archived) {
      this.form.enable();
    } else {
      this.form.disable();
    }
  }
}
