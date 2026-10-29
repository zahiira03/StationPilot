import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { DashboardContractError, DashboardService } from './dashboard.service';

describe('DashboardService', () => {
  let service: DashboardService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [DashboardService, provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(DashboardService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('retourne et conserve un montant encaissé de 300', () => {
    let result: number | undefined;
    service.getFuelKpis(2, '2026-09-01', '2026-10-01').subscribe(kpis => {
      result = kpis.fuelCollectedAmountMad;
    });

    const request = httpTesting.expectOne(request =>
      request.url === '/api/admin/stations/2/dashboard'
      && request.params.get('from') === '2026-09-01'
      && request.params.get('to') === '2026-10-01'
    );
    request.flush({ fuelCollectedAmountMad: 300, volumeLiters: 25, transactionCount: 1, hourlySales: [], salesBreakdown: [] });

    expect(result).toBe(300);
  });

  it('conserve explicitement la valeur zéro', () => {
    let result: number | undefined;
    service.getFuelKpis(1, '2026-09-01', '2026-10-01').subscribe(kpis => {
      result = kpis.fuelCollectedAmountMad;
    });

    httpTesting.expectOne(() => true).flush({
      fuelCollectedAmountMad: 0,
      volumeLiters: 0,
      transactionCount: 0,
      hourlySales: [],
      salesBreakdown: []
    });

    expect(result).toBe(0);
  });

  it('signale explicitement un ancien champ ou un champ absent', () => {
    let receivedError: unknown;
    service.getFuelKpis(1, '2026-09-01', '2026-10-01').subscribe({
      error: error => receivedError = error
    });

    httpTesting.expectOne(() => true).flush({
      fuelAmountMad: 300,
      volumeLiters: 25,
      transactionCount: 1
    });

    expect(receivedError).toBeInstanceOf(DashboardContractError);
    expect((receivedError as Error).message).toContain('fuelCollectedAmountMad');
  });
});
