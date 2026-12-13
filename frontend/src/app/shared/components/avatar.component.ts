import { Component, computed, input } from '@angular/core';

/** Initials on a colour derived from the name, so that a person is recognised at a glance. */
@Component({
  selector: 'app-avatar',
  template: `<span [style.background]="color()" [title]="name()" aria-hidden="true">{{
      initials()
    }}</span>
    <span class="sr-only">{{ name() }}</span>`,
  styles: `
    span[aria-hidden] {
      display: inline-grid;
      place-items: center;
      width: 1.75rem;
      height: 1.75rem;
      border-radius: 50%;
      color: #fff;
      font-size: 0.7rem;
      font-weight: 700;
      text-transform: uppercase;
    }
  `,
})
export class AvatarComponent {
  readonly name = input.required<string>();

  protected readonly initials = computed(() => this.name().slice(0, 2));
  protected readonly color = computed(() => {
    const hash = [...this.name()].reduce((sum, char) => sum * 31 + char.charCodeAt(0), 7);
    return `hsl(${Math.abs(hash) % 360} 55% 42%)`;
  });
}
