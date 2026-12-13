import { computed, signal } from '@angular/core';
import { Observable, Subscription } from 'rxjs';
import { Page } from '../../core/models';

/** A server side list shown page by page, with a "load more" button. */
export class PagedList<T> {
  readonly items = signal<T[]>([]);
  readonly loading = signal(false);
  readonly total = signal(0);
  readonly hasMore = computed(() => this.items().length < this.total());

  private page = 0;
  private current?: Subscription;

  constructor(
    private readonly fetch: (page: number) => Observable<Page<T>>,
    private readonly onError: (error: unknown) => void,
  ) {}

  /** Loads from the first page, replacing what is shown once it arrives. */
  reload(): void {
    this.load(0);
  }

  loadMore(): void {
    if (!this.loading() && this.hasMore()) {
      this.load(this.page + 1);
    }
  }

  private load(page: number): void {
    this.current?.unsubscribe();
    this.loading.set(true);
    this.current = this.fetch(page).subscribe({
      next: (result) => {
        this.page = result.page;
        this.total.set(result.totalElements);
        this.items.update((items) => (page === 0 ? result.content : [...items, ...result.content]));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.onError(error);
      },
    });
  }
}
