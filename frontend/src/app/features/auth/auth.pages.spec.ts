import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { authResponse } from '../../../testing/fixtures';
import { LoginPage } from './login.page';
import { RegisterPage } from './register.page';
import { safeReturnUrl } from './return-url';

function type(fixture: ComponentFixture<unknown>, autocomplete: string, value: string): void {
  const input = fixture.nativeElement.querySelector(
    `input[autocomplete="${autocomplete}"]`,
  ) as HTMLInputElement;
  input.value = value;
  input.dispatchEvent(new Event('input'));
}

function button(fixture: ComponentFixture<unknown>, text: string): HTMLButtonElement {
  const buttons = [...fixture.nativeElement.querySelectorAll('button')] as HTMLButtonElement[];
  return buttons.find((candidate) => candidate.textContent?.includes(text))!;
}

describe('authentication pages', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('signs in with the demo account in one click', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const fixture = TestBed.createComponent(LoginPage);
    await fixture.whenStable();

    button(fixture, 'compte de démo').click();

    const request = http.expectOne('/api/auth/login');
    expect(request.request.body).toEqual({ email: 'demo@taskflow.dev', password: 'demo1234' });
    request.flush(authResponse());
    expect(navigate).toHaveBeenCalledWith('/');
  });

  it('does not call the server while the registration form is invalid', async () => {
    const fixture = TestBed.createComponent(RegisterPage);
    await fixture.whenStable();

    button(fixture, 'Créer mon compte').click();
    await fixture.whenStable();

    http.expectNone('/api/auth/register');
    expect(fixture.nativeElement.textContent).toContain('Ce champ est obligatoire');
  });

  it('shows the server errors under their fields', async () => {
    const fixture = TestBed.createComponent(RegisterPage);
    await fixture.whenStable();
    type(fixture, 'email', 'demo@taskflow.dev');
    type(fixture, 'username', 'demo');
    type(fixture, 'new-password', 'demo1234');

    button(fixture, 'Créer mon compte').click();
    http
      .expectOne('/api/auth/register')
      .flush(
        { detail: 'Conflit', errors: [{ field: 'email', message: 'Un compte existe déjà' }] },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();

    const field = fixture.nativeElement.querySelector('input[type="email"]') as HTMLInputElement;
    expect(field.getAttribute('aria-invalid')).toBe('true');
    expect(fixture.nativeElement.textContent).toContain('Un compte existe déjà');
  });

  it('never returns to another site after signing in', () => {
    expect(safeReturnUrl('/espaces/1')).toBe('/espaces/1');
    expect(safeReturnUrl('//evil.example')).toBe('/');
    expect(safeReturnUrl('https://evil.example')).toBe('/');
    expect(safeReturnUrl(undefined)).toBe('/');
  });
});
