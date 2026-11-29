import { HttpErrorResponse } from '@angular/common/http';

/** Error body returned by the API (Problem Details, RFC 9457). */
export interface ProblemDetails {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  errors?: { field: string; message: string }[];
}

/** Returns the problem sent by the API, or an empty object for any other kind of failure. */
export function problemOf(error: unknown): ProblemDetails {
  if (error instanceof HttpErrorResponse && typeof error.error === 'object' && error.error) {
    return error.error as ProblemDetails;
  }
  return {};
}
