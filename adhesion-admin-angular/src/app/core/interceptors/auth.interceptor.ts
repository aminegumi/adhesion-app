import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { environment } from '../../../environments/environment';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const url = new URL(req.url, window.location.origin);
  const api = new URL(environment.apiUrl, window.location.origin);
  if (url.origin !== api.origin || !url.pathname.startsWith(api.pathname.replace(/\/$/, '') + '/')) return next(req);
  if (url.pathname === api.pathname + '/auth/login') return next(req);
  const auth = inject(AuthService);
  const token = auth.getToken();
  if (token && !req.headers.has('Authorization')) req = req.clone({setHeaders: {Authorization: `Bearer ${token}`}});
  return next(req).pipe(catchError((error: HttpErrorResponse) => {
    if (error.status === 401 && token && auth.getToken() === token) auth.invalidateSession();
    return throwError(() => error);
  }));
};
