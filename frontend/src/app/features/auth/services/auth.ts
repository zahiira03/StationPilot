import { HttpBackend, HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, finalize, shareReplay, tap } from 'rxjs';
import { TokenStorageService } from '../../../core/auth/token-storage';

import { LoginRequest } from '../models/login-request.model';
import { LoginResponse } from '../models/login-response.model';
import { PasswordChangeRequest } from '../models/password-change-request.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly raw = new HttpClient(inject(HttpBackend));
  private readonly storage = inject(TokenStorageService);
  private pendingRefresh?: Observable<LoginResponse>;

  refresh(): Observable<LoginResponse> {
    if (!this.pendingRefresh) {
      this.pendingRefresh = this.raw.post<LoginResponse>('/api/auth/refresh', {}, { withCredentials: true }).pipe(
        tap(response => this.storage.saveToken(response.accessToken, response.expiresIn)),
        finalize(() => { this.pendingRefresh = undefined; }),
        shareReplay({ bufferSize: 1, refCount: false })
      );
    }
    return this.pendingRefresh;
  }

  logout(): Observable<void> {
    return this.raw.post<void>('/api/auth/logout', {}, { withCredentials: true }).pipe(finalize(() => this.storage.clear()));
  }

  private readonly loginUrl = '/api/auth/login';
  private readonly passwordChangeUrl =
    '/api/app-users/me/password';

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      this.loginUrl,
      request
    );
  }

  changePassword(
    request: PasswordChangeRequest
  ): Observable<void> {
    return this.http.patch<void>(
      this.passwordChangeUrl,
      request
    );
  }
}