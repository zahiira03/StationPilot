import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  Nozzle,
  NozzleRequest,
  NozzleStatus,
  NozzleSummary
} from '../models/nozzle.model';

@Injectable({ providedIn: 'root' })
export class NozzleService {
  private readonly http = inject(HttpClient);
  private readonly nozzlesUrl = '/api/nozzles';

  findAllByPump(pumpId: number): Observable<NozzleSummary[]> {
    return this.http.get<NozzleSummary[]>(
      `${this.nozzlesUrl}/pumps/${pumpId}`
    );
  }

  findById(nozzleId: number): Observable<Nozzle> {
    return this.http.get<Nozzle>(`${this.nozzlesUrl}/${nozzleId}`);
  }

  create(request: NozzleRequest): Observable<Nozzle> {
    return this.http.post<Nozzle>(this.nozzlesUrl, request);
  }

  update(nozzleId: number, request: NozzleRequest): Observable<Nozzle> {
    return this.http.put<Nozzle>(
      `${this.nozzlesUrl}/${nozzleId}`,
      request
    );
  }

  changeStatus(
    nozzleId: number,
    nozzleStatus: NozzleStatus
  ): Observable<Nozzle> {
    return this.http.patch<Nozzle>(
      `${this.nozzlesUrl}/${nozzleId}/status`,
      { nozzleStatus }
    );
  }

  delete(nozzleId: number): Observable<void> {
    return this.http.delete<void>(`${this.nozzlesUrl}/${nozzleId}`);
  }
}
