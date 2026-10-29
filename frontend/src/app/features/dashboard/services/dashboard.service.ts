import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';

import { DashboardTank, FuelKpis, TopProduct } from '../models/dashboard.model';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  getTanks(stationId: number): Observable<DashboardTank[]> {
    return this.http.get<DashboardTank[]>(`/api/tanks/stations/${stationId}`);
  }

  getTopProducts(stationId: number, from: string, to: string): Observable<TopProduct[]> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<TopProduct[]>(`/api/admin/stations/${stationId}/dashboard/top-products`, { params });
  }

  getFuelKpis(stationId: number, from: string, to: string): Observable<FuelKpis> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<unknown>(`/api/admin/stations/${stationId}/dashboard`, { params }).pipe(
      map(response => this.validateFuelKpis(response))
    );
  }

  private validateFuelKpis(response: unknown): FuelKpis {
    if (!this.isObject(response)) {
      throw new DashboardContractError('La réponse KPI carburant n’est pas un objet JSON valide.');
    }

    return {
      fuelCollectedAmountMad: this.requireFiniteNumber(response, 'fuelCollectedAmountMad'),
      volumeLiters: this.requireFiniteNumber(response, 'volumeLiters'),
      transactionCount: this.requireFiniteNumber(response, 'transactionCount'),
      hourlySales: this.requireArray(response, 'hourlySales').map((item, index) => {
        if (!this.isObject(item)) throw new DashboardContractError(`Le point horaire ${index} est invalide.`);
        return { hour: this.requireFiniteNumber(item, 'hour'), fuelAmountMad: this.requireFiniteNumber(item, 'fuelAmountMad'), shopAmountMad: this.requireFiniteNumber(item, 'shopAmountMad') };
      }),
      salesBreakdown: this.requireArray(response, 'salesBreakdown').map((item, index) => {
        if (!this.isObject(item) || typeof item['label'] !== 'string') throw new DashboardContractError(`La répartition ${index} est invalide.`);
        return { label: item['label'], amountMad: this.requireFiniteNumber(item, 'amountMad') };
      })
    };
  }

  private requireArray(response: Record<string, unknown>, field: string): unknown[] {
    const value = response[field];
    if (!Array.isArray(value)) throw new DashboardContractError(`Le champ « ${field} » est absent ou invalide dans la réponse du backend.`);
    return value;
  }

  private requireFiniteNumber(response: Record<string, unknown>, field: string): number {
    const value = response[field];
    if (typeof value !== 'number' || !Number.isFinite(value)) {
      throw new DashboardContractError(`Le champ « ${field} » est absent ou invalide dans la réponse du backend.`);
    }
    return value;
  }

  private isObject(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
  }
}

export class DashboardContractError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'DashboardContractError';
  }
}
