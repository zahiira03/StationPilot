import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { EMPTY, expand, reduce } from 'rxjs';
import { Alert, Measure, Movement, Page, Receipt, Supplier, Tank } from './supply.models';

@Injectable({ providedIn: 'root' })
export class SupplyService {
  private readonly http = inject(HttpClient);
  suppliers() { return this.http.get<Supplier[]>('/api/suppliers'); }
  tanks(stationId: number) { return this.http.get<Tank[]>(`/api/tanks/stations/${stationId}`); }
  receipts(stationId: number, page: number) { return this.page<Receipt>(`/api/delivery-receipts/stations/${stationId}`, page); }
  movements(stationId: number, page: number, tankId: number) {
    return this.page<Movement>(tankId ? `/api/stock-movements/tank/${tankId}` : `/api/stock-movements/station/${stationId}`, page);
  }
  measures(tankId: number, page: number) { return this.page<Measure>(`/api/tanks/${tankId}/measures`, page); }
  allMeasures(tankId: number) {
    let page = 0;
    return this.measures(tankId, page).pipe(
      expand(result => ++page < result.totalPages ? this.measures(tankId, page) : EMPTY),
      reduce((all, result) => all.concat(result.content), [] as Measure[])
    );
  }
  alerts(stationId: number, page: number) { return this.page<Alert>(`/api/alerts/stations/${stationId}`, page); }
  save<T>(method: 'post' | 'put' | 'patch' | 'delete', path: string, body: unknown = {}) {
    return this.http.request<T>(method.toUpperCase(), `/api/${path}`, { body });
  }
  private page<T>(url: string, page: number) {
    return this.http.get<Page<T>>(url, { params: new HttpParams().set('page', page).set('size', 20) });
  }
}
