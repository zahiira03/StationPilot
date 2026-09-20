import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';

import { CashRegisterSession, PageResponse } from '../models/fuel-transaction.model';

@Injectable({ providedIn: 'root' })
export class CashRegisterSessionService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/cash-register-sessions';
  private readonly currentSessionSubject = new BehaviorSubject<CashRegisterSession | null>(null);
  readonly currentSession$ = this.currentSessionSubject.asObservable();

  findCurrent(): Observable<CashRegisterSession> {
    return this.http.get<CashRegisterSession>(`${this.url}/current`).pipe(
      tap(session => this.currentSessionSubject.next(session))
    );
  }

  findMine(page = 0): Observable<PageResponse<CashRegisterSession>> {
    const params = new HttpParams().set('page', page).set('size', 20);
    return this.http.get<PageResponse<CashRegisterSession>>(`${this.url}/mine`, { params });
  }

  open(openingBalance: number): Observable<CashRegisterSession> {
    return this.http.post<CashRegisterSession>(`${this.url}/open`, { openingBalance }).pipe(
      tap(session => this.currentSessionSubject.next(session))
    );
  }
}
