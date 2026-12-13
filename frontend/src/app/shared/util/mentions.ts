export interface TextPart {
  text: string;
  mention: boolean;
}

/** Splits a text so that its @mentions can be highlighted, without ever building HTML. */
export function splitMentions(text: string, usernames: string[]): TextPart[] {
  const known = new Set(usernames.map((name) => name.toLowerCase()));
  return text
    .split(/(?<![\w.@-])(@[\w.-]{2,29}[\w])/g)
    .filter((part) => part !== '')
    .map((part) => ({
      text: part,
      mention: part.startsWith('@') && known.has(part.slice(1).toLowerCase()),
    }));
}

/** The mention being typed right before the cursor, or null. */
export function mentionAt(text: string, cursor: number): { start: number; query: string } | null {
  const match = /(?:^|[^\w.@-])@([\w.-]*)$/.exec(text.slice(0, cursor));
  return match ? { start: cursor - match[1].length - 1, query: match[1] } : null;
}
