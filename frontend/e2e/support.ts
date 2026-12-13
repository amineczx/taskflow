import { APIRequestContext, Locator, Page, expect } from '@playwright/test';

export const PASSWORD = 'e2e-password-1';

export interface Account {
  email: string;
  username: string;
  token: string;
}

/** A name nobody else uses, so that the tests can run together and again. */
export function unique(prefix: string): string {
  return `${prefix}${Date.now().toString(36)}${Math.floor(Math.random() * 1e4)}`;
}

/** Calls the API directly, to prepare what a test is not about. */
export async function api<T>(
  request: APIRequestContext,
  method: 'GET' | 'POST',
  path: string,
  token?: string,
  data?: unknown,
): Promise<T> {
  const response = await request.fetch(`/api${path}`, {
    method,
    data,
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  expect(response.ok(), `${method} ${path} -> ${response.status()}`).toBe(true);
  return (await response.json()) as T;
}

export async function createAccount(request: APIRequestContext, name: string): Promise<Account> {
  const username = unique(name);
  const email = `${username}@e2e.test`;
  const session = await api<{ accessToken: string }>(request, 'POST', '/auth/register', undefined, {
    email,
    username,
    password: PASSWORD,
  });
  return { email, username, token: session.accessToken };
}

export async function signIn(page: Page, account: Account): Promise<void> {
  await page.goto('/connexion');
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Mot de passe').fill(PASSWORD);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('button', { name: 'Déconnexion' })).toBeVisible();
}

/** A workspace with a board of two columns and two cards in the first one. */
export async function createBoard(request: APIRequestContext, owner: Account) {
  const { token } = owner;
  const workspace = await api<{ id: number }>(request, 'POST', '/workspaces', token, {
    name: unique('Espace '),
  });
  const board = await api<{ id: number }>(
    request,
    'POST',
    `/workspaces/${workspace.id}/boards`,
    token,
    { title: 'Sprint', color: '#2563eb' },
  );
  const lists = `/boards/${board.id}/lists`;
  const todo = await api<{ id: number }>(request, 'POST', lists, token, { title: 'À faire' });
  await api(request, 'POST', lists, token, { title: 'Terminé' });
  for (const title of ['Première carte', 'Deuxième carte']) {
    await api(request, 'POST', `/lists/${todo.id}/cards`, token, { title });
  }
  return { workspaceId: workspace.id, boardId: board.id };
}

export function column(page: Page, title: string): Locator {
  return page.getByRole('list', { name: `Cartes de ${title}` });
}

/** The CDK follows pointer movements: a single jump would not be seen as a drag. */
export async function drag(page: Page, source: Locator, target: Locator): Promise<void> {
  const from = (await source.boundingBox())!;
  const to = (await target.boundingBox())!;
  await page.mouse.move(from.x + from.width / 2, from.y + from.height / 2);
  await page.mouse.down();
  await page.mouse.move(to.x + to.width / 2, to.y + to.height / 2, { steps: 20 });
  await page.mouse.up();
}
