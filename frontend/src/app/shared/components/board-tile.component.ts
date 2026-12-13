import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Board } from '../../core/models';

@Component({
  selector: 'app-board-tile',
  imports: [RouterLink, DatePipe],
  template: `
    <a [routerLink]="['/tableaux', board().id]" [style.border-top-color]="board().color">
      <strong>{{ board().title }}</strong>
      <span class="muted">Modifié le {{ board().updatedAt | date: 'd MMM, HH:mm' }}</span>
    </a>
  `,
  styles: `
    a {
      display: grid;
      gap: 0.5rem;
      height: 100%;
      padding: 1rem;
      border: 1px solid var(--border);
      border-top: 6px solid;
      border-radius: var(--radius);
      background: var(--surface);
      color: var(--text);
      text-decoration: none;
      overflow-wrap: anywhere;
      transition: box-shadow 0.15s;
    }
    a:hover {
      box-shadow: var(--shadow);
    }
    span {
      font-size: 0.8rem;
    }
  `,
})
export class BoardTileComponent {
  readonly board = input.required<Board>();
}
