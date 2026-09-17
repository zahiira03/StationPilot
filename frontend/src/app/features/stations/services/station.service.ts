import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { StationRequest } from '../models/station-request.model';
import { Station } from '../models/station.model';

@Injectable({
  providedIn: 'root'
})
export class StationService {
  private readonly http = inject(HttpClient);
  private readonly stationsUrl = '/api/stations';

  findAll(): Observable<Station[]> {
    return this.http.get<Station[]>(
      this.stationsUrl
    );
  }

  findById(stationId: number): Observable<Station> {
    return this.http.get<Station>(
      `${this.stationsUrl}/${stationId}`
    );
  }

  create(request: StationRequest): Observable<Station> {
    return this.http.post<Station>(
      this.stationsUrl,
      request
    );
  }

  update(
    stationId: number,
    request: StationRequest
  ): Observable<Station> {
    return this.http.put<Station>(
      `${this.stationsUrl}/${stationId}`,
      request
    );
  }

  delete(stationId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.stationsUrl}/${stationId}`
    );
  }
}