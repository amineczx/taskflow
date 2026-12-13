import { HttpErrorResponse } from '@angular/common/http';

/** The parts of an RFC 7807 response the interface uses. */
export interface Problem {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
  /** On a version conflict, the resource as it is now. */
  current?: unknown;
}

interface ProblemBody {
  detail?: string;
  errors?: { field: string; message: string }[];
  current?: unknown;
}

export function toProblem(error: unknown): Problem {
  if (!(error instanceof HttpErrorResponse)) {
    return { status: 0, message: 'Une erreur inattendue est survenue', fieldErrors: {} };
  }
  if (error.status === 0 || error.status >= 502) {
    return { status: error.status, message: 'Le serveur est injoignable', fieldErrors: {} };
  }
  const body = (error.error ?? {}) as ProblemBody;
  return {
    status: error.status,
    message: body.detail ?? 'Une erreur est survenue',
    fieldErrors: Object.fromEntries((body.errors ?? []).map((e) => [e.field, e.message])),
    current: body.current,
  };
}
