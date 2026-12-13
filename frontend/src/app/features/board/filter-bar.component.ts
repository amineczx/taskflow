import { Component, input, output } from '@angular/core';
import { Label, UserSummary } from '../../core/models';
import { CardFilter, NO_FILTER } from './board-logic';

@Component({
  selector: 'app-filter-bar',
  template: `
    <div class="bar" role="search" aria-label="Filtrer les cartes">
      <input
        type="search"
        aria-label="Filtrer par titre"
        placeholder="Filtrer par titre"
        [value]="filter().text"
        (input)="set({ text: value($event) })"
      />
      <select aria-label="Filtrer par responsable" (change)="set({ assigneeId: id($event) })">
        <option value="" [selected]="filter().assigneeId === null">Tous les membres</option>
        @for (member of members(); track member.id) {
          <option [value]="member.id" [selected]="filter().assigneeId === member.id">
            {{ member.username }}
          </option>
        }
      </select>
      <select aria-label="Filtrer par étiquette" (change)="set({ labelId: id($event) })">
        <option value="" [selected]="filter().labelId === null">Toutes les étiquettes</option>
        @for (label of labels(); track label.id) {
          <option [value]="label.id" [selected]="filter().labelId === label.id">
            {{ label.name }}
          </option>
        }
      </select>
      <select aria-label="Filtrer par échéance" (change)="set({ due: due($event) })">
        <option value="" [selected]="!filter().due">Toutes les échéances</option>
        <option value="overdue" [selected]="filter().due === 'overdue'">En retard</option>
        <option value="week" [selected]="filter().due === 'week'">Dans les 7 jours</option>
        <option value="none" [selected]="filter().due === 'none'">Sans échéance</option>
      </select>
      @if (filter() !== noFilter) {
        <button type="button" class="link-button" (click)="filterChange.emit(noFilter)">
          Effacer les filtres
        </button>
      }
    </div>
  `,
  styles: `
    .bar {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.5rem;
      padding: 0.5rem 1rem 0;
    }
    input,
    select {
      width: auto;
      max-width: 14rem;
      padding: 0.3rem 0.5rem;
      font-size: 0.85rem;
    }
  `,
})
export class FilterBarComponent {
  readonly filter = input.required<CardFilter>();
  readonly labels = input.required<Label[]>();
  readonly members = input.required<UserSummary[]>();
  readonly filterChange = output<CardFilter>();

  protected readonly noFilter = NO_FILTER;

  protected set(change: Partial<CardFilter>): void {
    const next = { ...this.filter(), ...change };
    const empty = !next.text && next.assigneeId === null && next.labelId === null && !next.due;
    this.filterChange.emit(empty ? NO_FILTER : next);
  }

  protected value(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  protected id(event: Event): number | null {
    return Number(this.value(event)) || null;
  }

  protected due(event: Event): CardFilter['due'] {
    return this.value(event) as CardFilter['due'];
  }
}
