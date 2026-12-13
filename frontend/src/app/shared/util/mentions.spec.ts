import { mentionAt, splitMentions } from './mentions';

describe('mentions', () => {
  it('highlights known usernames only, keeping the punctuation outside', () => {
    const parts = splitMentions('@sara, voir @inconnu et a@demo.fr', ['Sara', 'demo']);

    expect(parts.filter((part) => part.mention).map((part) => part.text)).toEqual(['@sara']);
    expect(parts.map((part) => part.text).join('')).toBe('@sara, voir @inconnu et a@demo.fr');
  });

  it('detects the mention being typed', () => {
    expect(mentionAt('salut @sa', 9)).toEqual({ start: 6, query: 'sa' });
    expect(mentionAt('a@sa', 4)).toBeNull();
    expect(mentionAt('salut', 5)).toBeNull();
  });
});
