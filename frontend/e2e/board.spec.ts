import { expect, test } from '@playwright/test';
import { column, createAccount, createBoard, drag, signIn, unique } from './support';

test('creates a workspace, a board, a column and a card', async ({ page, request }) => {
  await signIn(page, await createAccount(request, 'chef'));

  await page.getByRole('button', { name: 'Nouvel espace' }).click();
  await page.getByLabel("Nom de l'espace").fill(unique('Équipe '));
  await page.getByRole('button', { name: 'Créer', exact: true }).click();

  await page.getByRole('button', { name: 'Nouveau tableau' }).click();
  await page.getByLabel('Titre du tableau').fill('Refonte du site');
  await page.getByRole('button', { name: 'Créer', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Refonte du site' })).toBeVisible();

  await page.getByRole('button', { name: '+ Ajouter une colonne' }).click();
  await page.getByLabel('Titre de la nouvelle colonne').fill('Idées');
  await page.getByRole('button', { name: 'Ajouter la colonne' }).click();

  await page.getByRole('button', { name: '+ Ajouter une carte' }).click();
  await page.getByLabel('Titre de la nouvelle carte').fill('Choisir les couleurs');
  await page.getByLabel('Titre de la nouvelle carte').press('Enter');
  await expect(column(page, 'Idées').getByText('Choisir les couleurs')).toBeVisible();

  await page.reload();
  await expect(column(page, 'Idées').getByText('Choisir les couleurs')).toBeVisible();
});

test('moves cards by drag and drop and with the keyboard', async ({ page, request }) => {
  const owner = await createAccount(request, 'kanban');
  const { boardId } = await createBoard(request, owner);
  await signIn(page, owner);
  await page.goto(`/tableaux/${boardId}`);
  const todo = column(page, 'À faire');
  const done = column(page, 'Terminé');
  await expect(todo.getByRole('listitem')).toHaveCount(2);

  const saved = () =>
    page.waitForResponse((r) => r.url().endsWith('/position') && r.status() === 200);

  let move = saved();
  await drag(page, todo.getByText('Première carte'), done);
  await move;
  await expect(done.getByText('Première carte')).toBeVisible();

  move = saved();
  await todo.getByRole('button', { name: /Deuxième carte/ }).press('Alt+ArrowRight');
  await move;
  await expect(done.getByRole('listitem')).toHaveCount(2);

  await page.reload();
  await expect(done.getByRole('listitem')).toHaveCount(2);
  await expect(todo.getByRole('listitem')).toHaveCount(0);
});
