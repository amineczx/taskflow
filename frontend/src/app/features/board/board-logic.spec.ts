import { boardDetail, card } from '../../../testing/fixtures';
import { NO_FILTER, afterCardId, matches, withCardMoved } from './board-logic';

describe('board logic', () => {
  const all = [card(1), card(2), card(3)];

  it('finds the card after which a dropped card goes', () => {
    expect(afterCardId(all, all, 3, 0)).toBeNull();
    expect(afterCardId(all, all, 3, 1)).toBe(1);
    expect(afterCardId(all, all, 1, 2)).toBe(3);
  });

  it('keeps the hidden cards in place when a filter is on', () => {
    const visible = [all[2]];

    // dropped above the only visible card: just before it, not above the hidden ones
    expect(afterCardId(all, visible, 9, 0)).toBe(2);
    expect(afterCardId(all, visible, 9, 1)).toBe(3);
    expect(afterCardId(all, [], 9, 0)).toBe(3);
    expect(afterCardId([], [], 9, 0)).toBeNull();
  });

  it('moves a card from one column to another', () => {
    const lists = withCardMoved(boardDetail().lists, 2, 2, 4);

    expect(lists[0].cards.map((c) => c.id)).toEqual([1, 3]);
    expect(lists[1].cards.map((c) => c.id)).toEqual([4, 2]);
    expect(lists[1].cards[1].listId).toBe(2);
  });

  it('filters by title, assignee, label and due date', () => {
    const now = Date.parse('2026-03-10T12:00:00Z');
    const late = card(1, 1, {
      title: 'Corriger le Bug',
      assignee: { id: 7, username: 'sara' },
      labelIds: [3],
      dueDate: '2026-03-09T12:00:00Z',
    });

    expect(matches(late, { ...NO_FILTER, text: 'bug' }, now)).toBe(true);
    expect(matches(late, { ...NO_FILTER, assigneeId: 8 }, now)).toBe(false);
    expect(matches(late, { ...NO_FILTER, labelId: 3 }, now)).toBe(true);
    expect(matches(late, { ...NO_FILTER, due: 'overdue' }, now)).toBe(true);
    expect(matches(late, { ...NO_FILTER, due: 'week' }, now)).toBe(false);
    expect(matches(card(2), { ...NO_FILTER, due: 'none' }, now)).toBe(true);
  });
});
