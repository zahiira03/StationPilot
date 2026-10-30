import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { TokenStorageService } from './token-storage';
import { AuthService } from '../../features/auth/services/auth';
export const authGuard: CanActivateFn = () => {
 const storage=inject(TokenStorageService),router=inject(Router);
 if(storage.hasValidToken())return true;
 if(!storage.hasSession())return router.createUrlTree(['/login']);
 return inject(AuthService).refresh().pipe(map(()=>true),catchError(()=>{storage.clear();return of(router.createUrlTree(['/login']));}));
};
