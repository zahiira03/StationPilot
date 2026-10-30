import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { TokenStorageService } from './token-storage';
import { AuthService } from '../../features/auth/services/auth';
export const authInterceptor: HttpInterceptorFn = (request,next) => {
 const storage=inject(TokenStorageService),auth=inject(AuthService),router=inject(Router);
 if(!request.url.startsWith('/api/') || request.url.startsWith('/api/auth/'))return next(request);
 const authenticated=()=>request.clone({setHeaders:{Authorization:`Bearer ${storage.getToken()}`}});
 const failed=(error:unknown)=>{storage.clear();void router.navigate(['/login']);return throwError(()=>error);};
 if(!storage.getToken() && storage.hasSession())return auth.refresh().pipe(catchError(failed),switchMap(()=>next(authenticated())));
 if(!storage.getToken())return next(request);
 return next(authenticated()).pipe(catchError(error=>{
  if(!(error instanceof HttpErrorResponse) || error.status!==401)return throwError(()=>error);
  return auth.refresh().pipe(catchError(failed),switchMap(()=>next(authenticated())));
 }));
};
