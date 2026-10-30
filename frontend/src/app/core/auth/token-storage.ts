import { Injectable } from '@angular/core';

import { SessionUser, UserRole } from './session-user.model';

@Injectable({
  providedIn: 'root'
})
export class TokenStorageService {
  private readonly accessTokenKey = 'access_token';
  private readonly expirationKey = 'access_token_expiration';

  saveToken(accessToken: string, expiresIn: number): void {
    const expirationTime = Date.now() + expiresIn * 1000;

    sessionStorage.setItem(this.accessTokenKey, accessToken);
    sessionStorage.setItem(
      this.expirationKey,
      expirationTime.toString()
    );
  }

  getToken(): string | null {
    if (this.isTokenExpired()) {
      return null;
    }

    return sessionStorage.getItem(this.accessTokenKey);
  }

  hasSession(): boolean { return sessionStorage.getItem(this.accessTokenKey) !== null; }

  hasValidToken(): boolean {
    return this.getToken() !== null;
  }

  getCurrentUser(): SessionUser | null {
    const token = this.getToken();

    if (!token) {
      return null;
    }

    try {
      const payload = JSON.parse(this.decodeBase64Url(token.split('.')[1])) as Record<string, unknown>;
      const roles = Array.isArray(payload['roles'])
        ? payload['roles']
            .filter((role): role is string => typeof role === 'string')
            .map((role) => role.replace(/^ROLE_/, ''))
            .filter((role): role is UserRole =>
              ['ADMIN', 'OPERATOR', 'CASHIER'].includes(role)
            )
        : [];

      if (
        typeof payload['userId'] !== 'number' ||
        typeof payload['stationId'] !== 'number' ||
        typeof payload['sub'] !== 'string' ||
        roles.length === 0
      ) {
        return null;
      }

      return {
        userId: payload['userId'],
        username: payload['sub'],
        stationId: payload['stationId'],
        roles,
        mustChangePassword: payload['mustChangePassword'] === true
      };
    } catch {
      return null;
    }
  }

  hasAnyRole(...roles: UserRole[]): boolean {
    const user = this.getCurrentUser();
    return user !== null && roles.some((role) => user.roles.includes(role));
  }

  clear(): void {
    sessionStorage.removeItem(this.accessTokenKey);
    sessionStorage.removeItem(this.expirationKey);
  }

  private isTokenExpired(): boolean {
    const expiration = sessionStorage.getItem(this.expirationKey);

    if (!expiration) {
      return true;
    }

    return Date.now() >= Number(expiration);
  }

  private decodeBase64Url(value: string | undefined): string {
    if (!value) {
      throw new Error('Invalid JWT payload');
    }

    const normalized = value.replace(/-/g, '+').replace(/_/g, '/');
    const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=');
    const decoded = atob(padded);
    const bytes = Uint8Array.from(decoded, (character) => character.charCodeAt(0));
    return new TextDecoder().decode(bytes);
  }
}
