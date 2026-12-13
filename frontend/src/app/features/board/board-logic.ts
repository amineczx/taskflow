import { CardSummary, Column } from '../../core/models';

export interface CardFilter {
  text: string;
  assigneeId: number | null;
  labelId: number | null;
  due: '' | 'overdue' | 'week' | 'none';
}

export const NO_FILTER: CardFilter = { text: '', assigneeId: null, labelId: null, due: '' };

const WEEK = 7 * 24 * 3600 * 1000;

export function matches(card: CardSummary, filter: CardFilter, now = Date.now()): boolean {
  if (filter.text && !card.title.toLowerCase().includes(filter.text.trim().toLowerCase())) {
    return false;
  }
  if (filter.assigneeId !== null && card.assignee?.id !== filter.assigneeId) {
    return false;
  }
  if (filter.labelId !== null && !card.labelIds.includes(filter.labelId)) {
    return false;
  }
  if (!filter.due) {
    return true;
  }
  if (filter.due === 'none') {
    return !card.dueDate;
  }
  if (!card.dueDate) {
    return false;
  }
  const left = Date.parse(card.dueDate) - now;
  return filter.due === 'overdue' ? left < 0 : left >= 0 && left <= WEEK;
}

/**
 * The card after which a dropped card goes, null for the top of the list. {@code index} counts the
 * cards on screen, which a filter may make fewer than those of the list.
 */
export function afterCardId(
  all: CardSummary[],
  visible: CardSummary[],
  movedId: number,
  index: number,
): number | null {
  const others = all.filter((card) => card.id !== movedId);
  const shown = visible.filter((card) => card.id !== movedId);
  if (index < shown.length) {
    // right before the card that was under the pointer
    const position = others.findIndex((card) => card.id === shown[index].id);
    return position > 0 ? others[position - 1].id : null;
  }
  const last = shown.at(-1) ?? others.at(-1);
  return last ? last.id : null;
}

/** The columns as they will be once the card has moved, to show the result without waiting. */
export function withCardMoved(
  lists: Column[],
  cardId: number,
  targetListId: number,
  after: number | null,
): Column[] {
  const card = lists.flatMap((list) => list.cards).find((candidate) => candidate.id === cardId);
  if (!card) {
    return lists;
  }
  return lists.map((list) => {
    const cards = list.cards.filter((candidate) => candidate.id !== cardId);
    if (list.id === targetListId) {
      const at = after === null ? 0 : cards.findIndex((candidate) => candidate.id === after) + 1;
      cards.splice(at, 0, { ...card, listId: targetListId });
    }
    return { ...list, cards };
  });
}
