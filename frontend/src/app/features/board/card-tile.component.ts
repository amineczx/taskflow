import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { CardSummary, Label } from '../../core/models';
import { AvatarComponent } from '../../shared/components/avatar.component';

@Component({
  selector: 'app-card-tile',
  imports: [DatePipe, AvatarComponent],
  template: `
    @if (cardLabels().length) {
      <span class="labels">
        @for (label of cardLabels(); track label.id) {
          <span class="label" [style.background]="label.color">{{ label.name }}</span>
        }
      </span>
    }
    <span class="title">{{ card().title }}</span>
    <span class="meta">
      @if (card().dueDate; as due) {
        <span class="badge" [class.late]="isLate()">
          <span class="sr-only">Échéance</span>⏱ {{ due | date: 'd MMM' }}
        </span>
      }
      @if (card().hasDescription) {
        <span title="A une description"
          ><span aria-hidden="true">≡</span><span class="sr-only">A une description</span></span
        >
      }
      @if (card().checklistTotal) {
        <span class="badge">
          <span class="sr-only">Checklist</span>☑ {{ card().checklistDone }}/{{
            card().checklistTotal
          }}
        </span>
      }
      @if (card().commentCount) {
        <span class="badge">
          <span class="sr-only">Commentaires</span>💬 {{ card().commentCount }}
        </span>
      }
      @if (card().assignee; as assignee) {
        <app-avatar class="assignee" [name]="assignee.username" />
      }
    </span>
  `,
  styles: `
    :host {
      display: grid;
      gap: 0.4rem;
    }
    .labels {
      display: flex;
      flex-wrap: wrap;
      gap: 0.25rem;
    }
    .label {
      padding: 0 0.45rem;
      border-radius: 999px;
      color: #fff;
      font-size: 0.7rem;
      font-weight: 700;
      text-shadow: 0 1px 2px rgb(0 0 0 / 50%);
    }
    .title {
      overflow-wrap: anywhere;
    }
    .meta {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.4rem;
      color: var(--muted);
      font-size: 0.8rem;
    }
    .late {
      background: var(--danger);
      color: var(--surface);
    }
    .assignee {
      margin-left: auto;
    }
  `,
})
export class CardTileComponent {
  readonly card = input.required<CardSummary>();
  readonly labels = input.required<Label[]>();

  protected readonly cardLabels = computed(() =>
    this.labels().filter((label) => this.card().labelIds.includes(label.id)),
  );
  protected readonly isLate = computed(() => {
    const due = this.card().dueDate;
    return due !== undefined && Date.parse(due) < Date.now();
  });
}
