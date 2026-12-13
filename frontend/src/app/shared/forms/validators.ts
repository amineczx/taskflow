import { AbstractControl, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { FormGroup } from '@angular/forms';
import { Problem } from '../../core/errors/problem';

// the same rules as the server, which remains the judge
export const usernameValidators: ValidatorFn[] = [
  Validators.required,
  Validators.pattern(/^[A-Za-z0-9_.-]{3,30}$/),
];

export const emailValidators: ValidatorFn[] = [
  Validators.required,
  Validators.maxLength(254),
  Validators.pattern(/^[^\s@]+@[^\s@]+$/),
];

export const passwordValidators: ValidatorFn[] = [Validators.required, passwordRule];

export function passwordRule(control: AbstractControl<string>): ValidationErrors | null {
  const value = control.value;
  if (!value) {
    return null;
  }
  const bytes = new TextEncoder().encode(value).length;
  const valid = value.length >= 8 && bytes <= 72 && /\p{L}/u.test(value) && /\d/.test(value);
  return valid ? null : { password: true };
}

/** Required, and not made of spaces only. */
export function notBlank(control: AbstractControl<string | null>): ValidationErrors | null {
  return control.value?.trim() ? null : { required: true };
}

/**
 * Puts the field errors of the server under the matching controls. Returns false when there is
 * none to show there, so that the caller displays the message elsewhere.
 */
export function applyServerErrors(form: FormGroup, problem: Problem): boolean {
  let applied = false;
  for (const [field, message] of Object.entries(problem.fieldErrors)) {
    const control = form.controls[field];
    if (control) {
      control.setErrors({ server: message });
      control.markAsTouched();
      applied = true;
    }
  }
  return applied;
}
