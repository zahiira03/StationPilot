import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { AppUser, AppUserRequest, UserStatus } from '../models/user.model';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly usersUrl = '/api/app-users';

  findAllByStation(stationId: number): Observable<AppUser[]> {
    return this.http.get<AppUser[]>(`${this.usersUrl}/stations/${stationId}`);
  }

  create(request: AppUserRequest): Observable<AppUser> {
    return this.http.post<AppUser>(this.usersUrl, request);
  }

  changeStatus(userId: number, userStatus: UserStatus): Observable<AppUser> {
    return this.http.patch<AppUser>(`${this.usersUrl}/${userId}/status`, { userStatus });
  }

  delete(userId: number): Observable<void> {
    return this.http.delete<void>(`${this.usersUrl}/${userId}`);
  }
}
