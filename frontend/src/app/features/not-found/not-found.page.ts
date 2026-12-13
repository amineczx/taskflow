import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found-page',
  imports: [RouterLink],
  template: `
    <div class="page">
      <div class="empty">
        <h1>404</h1>
        <p>Cette page n'existe pas ou a été déplacée.</p>
        <a class="button primary" routerLink="/">Retour à l'accueil</a>
      </div>
    </div>
  `,
})
export class NotFoundPage {}
