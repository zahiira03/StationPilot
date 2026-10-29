import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { LoginRequest } from '../models/login-request.model';
import { LoginResponse } from '../models/login-response.model';
import { PasswordChangeRequest } from '../models/password-change-request.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);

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