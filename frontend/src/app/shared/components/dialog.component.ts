import { Component, ElementRef, afterNextRender, input, output, viewChild } from '@angular/core';

/** A modal on the native dialog element, which traps the focus and closes on Escape. */
@Component({
  selector: 'app-dialog',
  template: `
    <dialog
      #dialog
      tabindex="-1"
      [class.wide]="wide()"
      [attr.aria-label]="title()"
      (close)="closed.emit()"
      (click)="closeOnBackdrop($event)"
      (keydown.escape)="$event.stopPropagation()"
    >
      <div class="content">
        <header>
          <h2>{{ title() }}</h2>
          <button type="button" class="icon-button" aria-label="Fermer" (click)="close()">×</button>
        </header>
        <ng-content />
      </div>
    </dialog>
  `,
  styles: `
    dialog {
      width: min(30rem, calc(100vw - 2rem));
      max-height: calc(100dvh - 2rem);
      padding: 0;
      border: 1px solid var(--border);
      border-radius: calc(var(--radius) * 1.5);
      background: var(--surface);
      color: var(--text);
      box-shadow: var(--shadow);
    }
    dialog.wide {
      width: min(52rem, calc(100vw - 2rem));
    }
    dialog::backdrop {
      background: rgb(8 12 24 / 55%);
    }
    .content {
      padding: 1.25rem;
    }
    header {
      display: flex;
      justify-content: space-between;
      align-items: start;
      gap: 1rem;
      margin-bottom: 1rem;
    }
    h2 {
      margin: 0;
      font-size: 1.15rem;
      overflow-wrap: anywhere;
    }
  `,
})
export class DialogComponent {
  readonly title = input.required<string>();
  readonly wide = input(false);
  readonly closed = output<void>();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    afterNextRender(() => this.dialog().nativeElement.showModal?.());
  }

  close(): void {
    const element = this.dialog().nativeElement;
    if (element.open) {
      element.close();
    } else {
      this.closed.emit();
    }
  }

  protected closeOnBackdrop(event: MouseEvent): void {
    // a click on the backdrop targets the dialog itself, a click inside targets its content
    if (event.target === this.dialog().nativeElement) {
      this.close();
    }
  }
}
