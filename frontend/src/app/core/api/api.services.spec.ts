import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BoardService } from './board.service';
import { CardService } from './card.service';
import { ProfileService } from './profile.service';
import { WorkspaceService } from './workspace.service';

describe('API services', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('searches a board with the criteria that are set only', () => {
    TestBed.inject(BoardService).search(4, { q: 'bug', labelId: 2, archived: false }).subscribe();

    const request = http.expectOne((r) => r.url === '/api/boards/4/cards').request;
    expect(request.params.keys().sort()).toEqual(['archived', 'labelId', 'page', 'q', 'size']);
  });

  it('moves a card after another one', () => {
    TestBed.inject(CardService).move(7, 3, null).subscribe();

    const request = http.expectOne('/api/cards/7/position').request;
    expect(request.method).toBe('PUT');
    expect(request.body).toEqual({ listId: 3, afterCardId: null });
  });

  it('adds and removes a label with the matching verb', () => {
    const cards = TestBed.inject(CardService);

    cards.setLabel(7, 2, true).subscribe();
    cards.setLabel(7, 3, false).subscribe();

    expect(http.expectOne('/api/cards/7/labels/2').request.method).toBe('PUT');
    expect(http.expectOne('/api/cards/7/labels/3').request.method).toBe('DELETE');
  });

  it('sends the password in the body of the account deletion', () => {
    TestBed.inject(ProfileService).deleteAccount('secret-1').subscribe();

    expect(http.expectOne('/api/users/me').request.body).toEqual({ password: 'secret-1' });
  });

  it('escapes the invitation token in the address', () => {
    TestBed.inject(WorkspaceService).previewInvitation('a/b').subscribe();

    http.expectOne('/api/invitations/a%2Fb');
  });
});
