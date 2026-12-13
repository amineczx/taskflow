import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID, computed, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { boardDetail, cardDetail } from '../../../testing/fixtures';
import { BoardStore } from './board.store';
import { CardDialogComponent } from './card-dialog.component';

registerLocaleData(localeFr);

describe('CardDialogComponent', () => {
  async function open(canEdit: boolean) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'fr' },
        {
          provide: BoardStore,
          useValue: {
            board: signal(boardDetail()),
            changes: new Subject(),
            canEditCards: computed(() => canEdit),
            reload: vi.fn(),
          },
        },
      ],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(CardDialogComponent);
    fixture.componentRef.setInput('cardId', 1);
    fixture.detectChanges();
    http.expectOne('/api/cards/1').flush(cardDetail());
    fixture.detectChanges();
    http
      .expectOne((request) => request.url === '/api/cards/1/comments')
      .flush({ content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 });
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;
    const title = () => element.querySelector('input[formcontrolname="title"]') as HTMLInputElement;
    return { fixture, http, element, title };
  }

  it('explains a version conflict and shows the current card', async () => {
    const { fixture, http, element, title } = await open(true);
    title().value = 'Mon titre';
    title().dispatchEvent(new Event('input'));

    (element.querySelector('button[type="submit"]') as HTMLButtonElement).click();
    const update = http.expectOne('/api/cards/1');
    expect(update.request.body).toMatchObject({ title: 'Mon titre', version: 0 });
    update.flush(
      { detail: 'Conflit', current: cardDetail({ title: 'Titre des autres', version: 3 }) },
      { status: 409, statusText: 'Conflict' },
    );
    await fixture.whenStable();

    expect(element.querySelector('[role="alert"]')?.textContent).toContain("quelqu'un d'autre");
    expect(title().value).toBe('Titre des autres');
  });

  it('is read only for a viewer', async () => {
    const { element, title } = await open(false);

    expect(title().disabled).toBe(true);
    expect(element.textContent).not.toContain('Enregistrer');
    expect(element.textContent).not.toContain('Supprimer la carte');
  });
});
