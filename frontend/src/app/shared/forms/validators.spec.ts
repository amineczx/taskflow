import { FormControl, FormGroup } from '@angular/forms';
import { applyServerErrors, passwordRule, usernameValidators } from './validators';

describe('form validators', () => {
  it.each([
    ['demo1234', true],
    ['short1', false],
    ['onlyletters', false],
    ['12345678', false],
    [`a1${'é'.repeat(36)}`, false],
  ])('applies the password rule of the server to %s', (value, valid) => {
    expect(passwordRule(new FormControl(value, { nonNullable: true })) === null).toBe(valid);
  });

  it('accepts only the characters a mention can capture', () => {
    expect(new FormControl('sara.b-2', usernameValidators).valid).toBe(true);
    expect(new FormControl('sara b', usernameValidators).valid).toBe(false);
  });

  it('puts server errors under their field', () => {
    const form = new FormGroup({ email: new FormControl('a@b.c') });

    const applied = applyServerErrors(form, {
      status: 409,
      message: 'Conflit',
      fieldErrors: { email: 'Déjà utilisé' },
    });

    expect(applied).toBe(true);
    expect(form.controls.email.errors).toEqual({ server: 'Déjà utilisé' });
  });
});
