import { DatePipe } from '@angular/common';
import {
  Component,
  ElementRef,
  computed,
  inject,
  input,
  signal,
  viewChild,
  OnInit,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DestroyRef } from '@angular/core';
import { filter } from 'rxjs';
import { CardService } from '../../core/api/card.service';
import { AuthService } from '../../core/auth/auth.service';
import { Comment } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { AvatarComponent } from '../../shared/components/avatar.component';
import { mentionAt, splitMentions } from '../../shared/util/mentions';
import { PagedList } from '../../shared/util/paged-list';
import { BoardStore } from './board.store';

@Component({
  selector: 'app-comment-list',
  imports: [AvatarComponent, DatePipe],
  templateUrl: './comment-list.component.html',
  styleUrl: './comment-list.component.scss',
})
export class CommentListComponent implements OnInit {
  protected readonly store = inject(BoardStore);
  private readonly cards = inject(CardService);
  private readonly toasts = inject(ToastService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly cardId = input.required<number>();

  protected readonly comments = new PagedList<Comment>(
    (page) => this.cards.comments(this.cardId(), page),
    (error) => this.toasts.failure(error),
  );
  protected readonly myId = computed(() => this.auth.user()?.id);
  protected readonly draft = signal('');
  protected readonly editing = signal<number | null>(null);
  private readonly mention = signal<{ start: number; query: string } | null>(null);
  private readonly textarea = viewChild<ElementRef<HTMLTextAreaElement>>('input');

  private readonly usernames = computed(
    () => this.store.board()?.members.map((member) => member.username) ?? [],
  );
  protected readonly suggestions = computed(() => {
    const mention = this.mention();
    if (!mention) {
      return [];
    }
    const query = mention.query.toLowerCase();
    return this.usernames()
      .filter((name) => name.toLowerCase().startsWith(query) && name.toLowerCase() !== query)
      .slice(0, 5);
  });

  ngOnInit(): void {
    this.comments.reload();
    this.store.changes
      .pipe(
        filter(
          (message) => message.cardId === this.cardId() && message.type.startsWith('COMMENT_'),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => this.comments.reload());
  }

  protected parts(content: string) {
    return splitMentions(content, this.usernames());
  }

  protected onInput(event: Event): void {
    const element = event.target as HTMLTextAreaElement;
    this.draft.set(element.value);
    this.mention.set(mentionAt(element.value, element.selectionStart));
  }

  protected onKey(event: KeyboardEvent): void {
    const suggestion = this.suggestions()[0];
    if (suggestion && (event.key === 'Enter' || event.key === 'Tab')) {
      event.preventDefault();
      this.complete(suggestion);
    } else if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
      event.preventDefault();
      this.send();
    }
  }

  protected complete(username: string): void {
    const mention = this.mention();
    const element = this.textarea()?.nativeElement;
    if (!mention || !element) {
      return;
    }
    const before = element.value.slice(0, mention.start);
    const after = element.value.slice(element.selectionStart);
    element.value = `${before}@${username} ${after}`;
    const cursor = before.length + username.length + 2;
    element.setSelectionRange(cursor, cursor);
    element.focus();
    this.draft.set(element.value);
    this.mention.set(null);
  }

  protected send(): void {
    const content = this.draft().trim();
    if (!content) {
      return;
    }
    this.cards.addComment(this.cardId(), content).subscribe({
      next: () => {
        this.draft.set('');
        const element = this.textarea()?.nativeElement;
        if (element) {
          element.value = '';
        }
        this.comments.reload();
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected save(comment: Comment, content: string): void {
    if (!content.trim()) {
      return;
    }
    this.cards.editComment(comment.id, content.trim()).subscribe({
      next: () => {
        this.editing.set(null);
        this.comments.reload();
      },
      error: (error: unknown) => this.toasts.failure(error),
    });
  }

  protected remove(comment: Comment): void {
    if (!confirm('Supprimer ce commentaire ?')) {
      return;
    }
    this.cards.deleteComment(comment.id).subscribe({
      next: () => this.comments.reload(),
      error: (error: unknown) => this.toasts.failure(error),
    });
  }
}
