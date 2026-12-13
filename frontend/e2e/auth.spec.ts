import { expect, test } from '@playwright/test';
import { PASSWORD, unique } from './support';

test('registers, signs out and signs in again', async ({ page }) => {
  const username = unique('nouveau');
  await page.goto('/');
  await expect(page).toHaveURL(/\/connexion/);

  await page.getByRole('link', { name: 'Créer un compte' }).click();
  await expect(page.getByRole('heading', { name: 'Créer un compte' })).toBeVisible();
  await page.getByLabel('Email').fill(`${username}@e2e.test`);
  await page.getByLabel("Nom d'utilisateur").fill(username);
  await page.getByLabel('Mot de passe').fill(PASSWORD);
  await page.getByRole('button', { name: 'Créer mon compte' }).click();
  await expect(page.getByRole('heading', { name: 'Mes espaces' })).toBeVisible();

  await page.getByRole('button', { name: 'Déconnexion' }).click();
  await expect(page).toHaveURL(/\/connexion/);

  await page.getByLabel('Email').fill(`${username}@e2e.test`);
  await page.getByLabel('Mot de passe').fill('wrong-password-1');
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('alert')).toBeVisible();

  await page.getByLabel('Mot de passe').fill(PASSWORD);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('link', { name: username })).toBeVisible();
});
