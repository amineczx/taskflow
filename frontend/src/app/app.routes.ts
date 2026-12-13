import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guards';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Accueil',
    canActivate: [authGuard],
    loadComponent: () => import('./features/home/home.page').then((m) => m.HomePage),
  },
  {
    path: 'connexion',
    title: 'Connexion',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login.page').then((m) => m.LoginPage),
  },
  {
    path: 'inscription',
    title: 'Inscription',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register.page').then((m) => m.RegisterPage),
  },
  {
    path: 'espaces/:workspaceId',
    title: 'Espace',
    canActivate: [authGuard],
    loadComponent: () => import('./features/workspace/workspace.page').then((m) => m.WorkspacePage),
  },
  {
    path: 'tableaux/:boardId',
    title: 'Tableau',
    canActivate: [authGuard],
    loadComponent: () => import('./features/board/board.page').then((m) => m.BoardPage),
  },
  {
    path: 'invitations/:token',
    title: 'Invitation',
    loadComponent: () =>
      import('./features/invitation/invitation.page').then((m) => m.InvitationPage),
  },
  {
    path: 'profil',
    title: 'Mon profil',
    canActivate: [authGuard],
    loadComponent: () => import('./features/profile/profile.page').then((m) => m.ProfilePage),
  },
  {
    path: '**',
    title: 'Page introuvable',
    loadComponent: () => import('./features/not-found/not-found.page').then((m) => m.NotFoundPage),
  },
];
