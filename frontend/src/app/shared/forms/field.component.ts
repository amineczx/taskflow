import { Component, computed, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { switchMap } from 'rxjs';

const MESSAGES: Record<string, string> = {
  required: 'Ce champ est obligatoire',
  pattern: 'Format invalide',
  password: '8 à 72 caractères, dont au moins une lettre et un chiffre',
  maxlength: 'Ce texte est trop long',
};

let nextId = 0;

/** A labelled input with its error message, linked to it for screen readers. */
@Component({
  selector: 'app-field',
  imports: [ReactiveFormsModule],
  template: `
    <label class="field" [for]="id">
      <span>{{ label() }}</span>
      <input
        [id]="id"
        [type]="type()"
        [formControl]="control()"
        [attr.autocomplete]="autocomplete()"
        [attr.placeholder]="placeholder()"
        [attr.aria-invalid]="error() ? true : null"
        [attr.aria-describedby]="error() ? id + '-error' : null"
      />
    </label>
    @if (error(); as message) {
      <p class="field-error" [id]="id + '-error'">{{ message }}</p>
    } @else if (hint()) {
      <p class="hint">{{ hint() }}</p>
    }
  `,
  styles: `
    :host {
      display: block;
    }
    p {
      margin: 0.25rem 0 0;
      font-size: 0.85rem;
    }
  `,
})
export class FieldComponent {
  readonly label = input.required<string>();
  readonly control = input.required<FormControl<string>>();
  readonly type = input('text');
  readonly autocomplete = input<string | null>(null);
  readonly placeholder = input<string | null>(null);
  readonly hint = input('');
  /** Message used for a format error, more helpful than the generic one. */
  readonly patternMessage = input<string | null>(null);

  protected readonly id = `field-${++nextId}`;

  // the state of a control is not a signal: count its events to recompute the message
  private readonly changes = signal(0);

  constructor() {
    toObservable(this.control)
      .pipe(
        switchMap((control) => control.events),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.changes.update((count) => count + 1));
  }

  protected readonly error = computed(() => {
    this.changes();
    const control = this.control();
    if (!control.touched || !control.errors) {
      return null;
    }
    const [key, value] = Object.entries(control.errors)[0];
    if (key === 'server') {
      return String(value);
    }
    return (key === 'pattern' && this.patternMessage()) || MESSAGES[key] || 'Valeur invalide';
  });
}
