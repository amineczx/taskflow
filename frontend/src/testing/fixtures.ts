import { AuthResponse, BoardDetail, CardDetail, CardSummary, User } from '../app/core/models';

export const USER: User = {
  id: 1,
  email: 'demo@taskflow.dev',
  username: 'demo',
  createdAt: '2026-01-01T00:00:00Z',
};

export function authResponse(suffix = '1'): AuthResponse {
  return {
    accessToken: `access-${suffix}`,
    refreshToken: `refresh-${suffix}`,
    expiresIn: 900,
    user: USER,
  };
}

export function signIn(suffix = '1'): void {
  const { accessToken, refreshToken, user } = authResponse(suffix);
  localStorage.setItem('taskflow.session', JSON.stringify({ accessToken, refreshToken, user }));
}

/** Lets the pending promises run. */
export function settle(): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve));
}

export function card(id: number, listId = 1, extra: Partial<CardSummary> = {}): CardSummary {
  return {
    id,
    listId,
    title: `Carte ${id}`,
    position: id * 1000,
    labelIds: [],
    hasDescription: false,
    checklistTotal: 0,
    checklistDone: 0,
    commentCount: 0,
    version: 0,
    ...extra,
  };
}

/** A board with two lists: cards 1, 2, 3 in the first one, card 4 in the second. */
export function boardDetail(extra: Partial<BoardDetail> = {}): BoardDetail {
  return {
    board: {
      id: 5,
      workspaceId: 1,
      title: 'Sprint',
      color: '#2563eb',
      archived: false,
      updatedAt: '2026-01-01T00:00:00Z',
    },
    role: 'MEMBER',
    lists: [
      { id: 1, title: 'À faire', position: 1000, cards: [card(1), card(2), card(3)] },
      { id: 2, title: 'Fait', position: 2000, cards: [card(4, 2)] },
    ],
    labels: [],
    members: [{ id: 1, username: 'demo' }],
    ...extra,
  };
}

export function cardDetail(extra: Partial<CardDetail> = {}): CardDetail {
  return {
    id: 1,
    boardId: 5,
    listId: 1,
    title: 'Carte 1',
    labelIds: [],
    checklist: [],
    archived: false,
    version: 0,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    ...extra,
  };
}
