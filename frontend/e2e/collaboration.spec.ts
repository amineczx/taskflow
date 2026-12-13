import { expect, test } from '@playwright/test';
import { api, column, createAccount, createBoard, signIn } from './support';

test('keeps two browsers in sync and notifies a mention', async ({ browser, request }) => {
  const owner = await createAccount(request, 'alice');
  const guest = await createAccount(request, 'bruno');
  const { workspaceId, boardId } = await createBoard(request, owner);
  const invitation = await api<{ token: string }>(
    request,
    'POST',
    `/workspaces/${workspaceId}/invitations`,
    owner.token,
    { email: guest.email, role: 'MEMBER' },
  );

  const alice = await (await browser.newContext()).newPage();
  const bruno = await (await browser.newContext()).newPage();
  await signIn(alice, owner);
  await signIn(bruno, guest);

  // the invited person joins through the link
  await bruno.goto(`/invitations/${invitation.token}`);
  await bruno.getByRole('button', { name: /Accepter|Rejoindre/ }).click();
  await expect(bruno).toHaveURL(new RegExp(`/espaces/${workspaceId}`));

  await alice.goto(`/tableaux/${boardId}`);
  await bruno.goto(`/tableaux/${boardId}`);
  const connected = alice.getByRole('list', { name: 'Membres connectés' });
  await expect(connected.getByRole('listitem')).toHaveCount(2);

  // a card added by one appears for the other without reloading
  await column(alice, 'À faire')
    .locator('..')
    .getByRole('button', { name: '+ Ajouter une carte' })
    .click();
  await alice.getByLabel('Titre de la nouvelle carte').fill('Carte partagée');
  await alice.getByLabel('Titre de la nouvelle carte').press('Enter');
  await expect(column(bruno, 'À faire').getByText('Carte partagée')).toBeVisible();

  // a comment with a mention reaches the other person at once
  await column(alice, 'À faire').getByText('Carte partagée').click();
  const composer = alice.getByLabel('Écrire un commentaire');
  await composer.pressSequentially(`Peux-tu regarder @${guest.username.slice(0, 6)}`);
  await alice.getByRole('button', { name: `@${guest.username}` }).click();
  await alice.getByRole('button', { name: 'Commenter' }).click();
  await expect(alice.locator('mark')).toHaveText(`@${guest.username}`);

  const bell = bruno.getByRole('button', { name: 'Notifications, 1 non lues' });
  await expect(bell).toBeVisible();
  await bell.click();
  await bruno.getByRole('button', { name: /vous a mentionné sur « Carte partagée »/ }).click();
  await expect(bruno.getByRole('dialog').getByText('Peux-tu regarder')).toBeVisible();
});
