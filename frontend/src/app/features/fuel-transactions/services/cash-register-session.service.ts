import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CashRegisterSession } from '../models/fuel-transaction.model';

@Injectable({ providedIn: 'root' })
export class CashRegisterSessionService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/cash-register-sessions';

  findCurrent(): Observable<CashRegisterSession> {
    return this.http.get<CashRegisterSession>(`${this.url}/current`);
  }

  open(openingBalance: number): Observable<CashRegisterSession> {
    return this.http.post<CashRegisterSession>(`${this.url}/open`, { openingBalance });
  }
}
