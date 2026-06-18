import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorResponse } from '../models/api-error.model';

export function getApiErrorMessage(err: HttpErrorResponse, fallback: string): string {
  const apiError = err.error as ApiErrorResponse | null;
  return apiError?.message ?? fallback;
}
