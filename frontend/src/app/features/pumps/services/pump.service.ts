import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  IslandPumps,
  Pump,
  PumpRequest,
  PumpStatus
} from '../models/pump.model';

@Injectable({
  providedIn: 'root'
})
export class PumpService {
  private readonly http = inject(HttpClient);
  private readonly pumpsUrl = '/api/pumps';

  findAllByStation(
    stationId: number
  ): Observable<IslandPumps[]> {
    return this.http.get<IslandPumps[]>(
      `${this.pumpsUrl}/stations/${stationId}`
    );
  }

  findById(pumpId: number): Observable<Pump> {
    return this.http.get<Pump>(
      `${this.pumpsUrl}/${pumpId}`
    );
  }

  create(request: PumpRequest): Observable<Pump> {
    return this.http.post<Pump>(
      this.pumpsUrl,
      request
    );
  }

  update(
    pumpId: number,
    request: PumpRequest
  ): Observable<Pump> {
    return this.http.put<Pump>(
      `${this.pumpsUrl}/${pumpId}`,
      request
    );
  }

  changeStatus(
    pumpId: number,
    pumpStatus: PumpStatus
  ): Observable<Pump> {
    return this.http.patch<Pump>(
      `${this.pumpsUrl}/${pumpId}/status`,
      {
        pumpStatus
      }
    );
  }

  delete(pumpId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.pumpsUrl}/${pumpId}`
    );
  }
}
