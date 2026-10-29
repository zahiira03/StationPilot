import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PageResponse } from '../../fuel-transactions/models/fuel-transaction.model';

import {
  ShopCategory, ShopCheckoutPayment, ShopItem, ShopItemCreateRequest, ShopItemPage,
  ShopItemUpdateRequest, ShopSale
} from '../models/shop.model';

@Injectable({ providedIn: 'root' })
export class ShopService {
  private readonly http = inject(HttpClient);
  findCategories(stationId: number): Observable<ShopCategory[]> {
    return this.http.get<ShopCategory[]>(`/api/shop-categories/station/${stationId}`);
  }
  createCategory(stationId: number, name: string): Observable<ShopCategory> {
    return this.http.post<ShopCategory>(`/api/shop-categories/station/${stationId}`, { name });
  }
  renameCategory(id: number, name: string): Observable<ShopCategory> {
    return this.http.put<ShopCategory>(`/api/shop-categories/${id}`, { name });
  }
  private readonly itemsUrl = '/api/shop-items';
  private readonly salesUrl = '/api/sales';

  findItems(stationId: number, page = 0, size = 100): Observable<ShopItemPage> {
    const params = new HttpParams().set('page', page).set('size', size).set('sort', 'name,asc');
    return this.http.get<ShopItemPage>(`${this.itemsUrl}/station/${stationId}`, { params });
  }

  createItem(request: ShopItemCreateRequest): Observable<ShopItem> {
    return this.http.post<ShopItem>(this.itemsUrl, request);
  }

  updateItem(id: number, request: ShopItemUpdateRequest): Observable<ShopItem> {
    return this.http.put<ShopItem>(`${this.itemsUrl}/${id}`, request);
  }

  uploadItemImage(id: number, file: File, altText: string): Observable<ShopItem> {
    const formData = new FormData();
    formData.append('file', file);
    if (altText.trim()) formData.append('altText', altText.trim());
    return this.http.post<ShopItem>(`${this.itemsUrl}/${id}/image`, formData);
  }

  deleteItemImage(id: number): Observable<ShopItem> {
    return this.http.delete<ShopItem>(`${this.itemsUrl}/${id}/image`);
  }

  adjustStock(id: number, request: {
    movementType: 'PURCHASE' | 'MANUAL_ADJUSTMENT' | 'LOSS' | 'DAMAGE';
    quantityChange: number;
    reason: string;
    reference: string | null;
  }): Observable<ShopItem> {
    return this.http.patch<ShopItem>(`${this.itemsUrl}/${id}/stock`, request);
  }

  createSale(lines: { shopItemId: number; quantity: number }[]): Observable<ShopSale> {
    return this.http.post<ShopSale>(this.salesUrl, { lines });
  }

  findPaidBySession(sessionId: number, page = 0, saleType?: ShopSale['saleType']): Observable<PageResponse<ShopSale>> {
    let params = new HttpParams().set('page', page).set('size', 20);
    if (saleType) params = params.set('saleType', saleType);
    return this.http.get<PageResponse<ShopSale>>(`${this.salesUrl}/session/${sessionId}`, { params });
  }

  checkout(saleId: number, payments: ShopCheckoutPayment[]): Observable<ShopSale> {
    return this.http.post<ShopSale>(`${this.salesUrl}/${saleId}/checkout`, { payments });
  }

  cancelSale(saleId: number): Observable<ShopSale> {
    return this.http.patch<ShopSale>(`${this.salesUrl}/${saleId}/cancel`, {});
  }
}
