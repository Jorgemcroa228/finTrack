import { HttpErrorResponse } from '@angular/common/http';

/** Turns an HTTP error into the message to show: the backend's { error } when there is one. */
export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor';
    }
    const message = error.error?.error;
    if (typeof message === 'string' && message.length > 0) {
      return message;
    }
  }
  return 'Ha ocurrido un error. Inténtalo de nuevo.';
}
