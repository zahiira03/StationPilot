import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  FuelTransaction,
  FuelTransactionCreateRequest,
  FuelSale,
  PaymentMethod,
  PageResponse
} from '../models/fuel-transaction.model';

@Injectable({ providedIn: 'root' })
export class FuelTransactionService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/fuel-transactions';

  create(request: FuelTransactionCreateRequest): Observable<FuelTransaction> {
    return this.http.post<FuelTransaction>(this.url, request);
  }

  start(transactionId: number): Observable<FuelTransaction> {
    return this.http.patch<FuelTransaction>(`${this.url}/${transactionId}/start`, {});
  }

  complete(transactionId: number, actualVolume: number, incidentReason?: string): Observable<FuelTransaction> {
    return this.http.patch<FuelTransaction>(`${this.url}/${transactionId}/complete`, {
      actualVolume,
      incidentReason: incidentReason?.trim() || null
    });
  }

  cancel(transactionId: number, reason: string): Observable<FuelTransaction> {
    return this.http.patch<FuelTransaction>(`${this.url}/${transactionId}/cancel`, { reason });
  }

  findAllByStation(stationId: number, page = 0, size = 20): Observable<PageResponse<FuelTransaction>> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'createdAt,desc');
    return this.http.get<PageResponse<FuelTransaction>>(`${this.url}/stations/${stationId}`, { params });
  }

  pay(
    transactionId: number,
    request: {
      paymentMethod: PaymentMethod;
      amount: number;
      status: 'COMPLETED' | 'FAILED';
      cashReceived: number | null;
      externalReference: string | null;
      failureReason: string | null;
      operationKey: string;
    }
  ): Observable<FuelSale> {
    return this.http.post<FuelSale>(`${this.url}/${transactionId}/payments`, request);
  }

  findAwaitingPaymentByStation(stationId: number, page = 0): Observable<PageResponse<FuelTransaction>> {
    const params = new HttpParams().set('page', page).set('size', 20);
    return this.http.get<PageResponse<FuelTransaction>>(`${this.url}/stations/${stationId}/awaiting-payment`, { params });
  }

  reportUnpaid(transactionId: number, reason: string): Observable<FuelSale> {
    return this.http.patch<FuelSale>(`${this.url}/${transactionId}/report-unpaid`, { reason });
  }
}
