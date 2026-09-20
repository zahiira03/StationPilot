import { HttpErrorResponse } from '@angular/common/http';
import { DecimalPipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { LucideBuilding2, LucideFuel, LucideGauge, LucideReceiptText, LucideShieldCheck, LucideTrendingUp, LucideUsers, LucideWarehouse } from '@lucide/angular';
import { finalize } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';
import { CashierHistory } from '../../components/cashier-history/cashier-history';
import { DashboardTank, FuelKpis, TopProduct } from '../../models/dashboard.model';
import { DashboardContractError, DashboardService } from '../../services/dashboard.service';

@Component({
  selector: 'app-dashboard',
  imports: [DecimalPipe, LucideBuilding2, LucideFuel, LucideGauge, LucideReceiptText, LucideShieldCheck, LucideTrendingUp, LucideUsers, LucideWarehouse, CashierHistory],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly dashboardService = inject(DashboardService);

  readonly user = this.tokenStorage.getCurrentUser();
  stations: Station[] = [];
  selectedStationId = 0;
  tanks: DashboardTank[] = [];
  topProducts: TopProduct[] = [];
  tanksLoading = false;
  productsLoading = false;
  tanksError = '';
  productsError = '';
  showAllTanks = false;
  productPeriod = 'today';
  readonly tankColors = ['#1db773', '#287cf3', '#ff6b21', '#f52e46'];
  private productRequest = 0;
  private tankRequest = 0;

  tankPercent(tank: DashboardTank): number {
    return tank.capacity > 0 ? Math.max(0, Math.min(100, Math.round(tank.currentStock / tank.capacity * 100))) : 0;
  }

  selectStation(value: string): void {
    this.selectedStationId = Number(value);
    this.loadFuelKpis(this.selectedStationId);
    this.loadTanks();
    this.loadTopProducts();
  }

  private loadTanks(): void {
    const request = ++this.tankRequest;
    this.tanksLoading = true;
    this.tanksError = '';
    this.tanks = [];
    this.showAllTanks = false;
    this.dashboardService.getTanks(this.selectedStationId).subscribe({
      next: tanks => { if (request === this.tankRequest) { this.tanks = tanks; this.tanksLoading = false; } },
      error: () => { if (request === this.tankRequest) { this.tanksError = 'Impossible de charger les niveaux des cuves.'; this.tanksLoading = false; } }
    });
  }

  loadTopProducts(period = this.productPeriod): void {
    this.productPeriod = period;
    if (!this.selectedStationId) return;
    const request = ++this.productRequest;
    const today = new Date();
    const start = new Date(today.getFullYear(), today.getMonth(), today.getDate());
    if (period === 'week') start.setDate(start.getDate() - 6);
    if (period === 'month') start.setDate(1);
    const end = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1);
    this.productsLoading = true;
    this.productsError = '';
    this.topProducts = [];
    this.dashboardService.getTopProducts(this.selectedStationId, this.toLocalDate(start), this.toLocalDate(end)).subscribe({
      next: products => { if (request === this.productRequest) { this.topProducts = products; this.productsLoading = false; } },
      error: () => { if (request === this.productRequest) { this.productsError = 'Impossible de charger les produits les plus vendus.'; this.productsLoading = false; } }
    });
  }
  isLoading = false;
  errorMessage = '';
  fuelKpis: FuelKpis | null = null;
  kpisLoading = false;
  kpisError = '';
  private readonly madFormatter = new Intl.NumberFormat('fr-FR', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  get isAdmin(): boolean { return this.user?.roles.includes('ADMIN') ?? false; }
  get isCashier(): boolean { return this.user?.roles.includes('CASHIER') ?? false; }
  get roleLabel(): string {
    return this.isAdmin ? 'Administrateur' : this.user?.roles.includes('OPERATOR') ? 'Opérateur' : 'Caissier';
  }
  get stationCount(): number { return this.stations.length; }
  get totalTankCount(): number { return this.stations.reduce((total, station) => total + station.tankCount, 0); }
  get totalPumpCount(): number { return this.stations.reduce((total, station) => total + station.pumpCount, 0); }
  get totalUserCount(): number { return this.stations.reduce((total, station) => total + station.userCount, 0); }
  get todayLabel(): string {
    return new Intl.DateTimeFormat('fr-FR', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' }).format(new Date());
  }
  formatFuelAmount(value: number): string { return this.madFormatter.format(value); }
  chartPoints(series: 'fuelAmountMad' | 'shopAmountMad'): string {
    const points = this.fuelKpis?.hourlySales ?? [];
    const maximum = Math.max(1, ...points.flatMap(point => [point.fuelAmountMad, point.shopAmountMad]));
    return Array.from({ length: 24 }, (_, hour) => {
      const value = points.find(point => point.hour === hour)?.[series] ?? 0;
      return `${20 + hour * (500 / 23)},${165 - value / maximum * 135}`;
    }).join(' ');
  }
  chartArea(series: 'fuelAmountMad' | 'shopAmountMad'): string { return `20,165 ${this.chartPoints(series)} 520,165`; }
  get breakdownTotal(): number { return this.fuelKpis?.salesBreakdown.reduce((sum, item) => sum + item.amountMad, 0) ?? 0; }
  breakdownPercent(amount: number): number { return this.breakdownTotal ? Math.round(amount / this.breakdownTotal * 100) : 0; }
  get donutBackground(): string {
    const colors = ['#2f80ed', '#34c759', '#f5a623', '#a66cff', '#ef4444'];
    let cursor = 0;
    const segments = (this.fuelKpis?.salesBreakdown ?? []).map((item, index) => {
      const start = cursor;
      cursor += this.breakdownTotal ? item.amountMad / this.breakdownTotal * 100 : 0;
      return `${colors[index % colors.length]} ${start}% ${cursor}%`;
    });
    return segments.length ? `conic-gradient(${segments.join(',')})` : 'conic-gradient(#e8edf4 0 100%)';
  }

  ngOnInit(): void {
    if (!this.isAdmin) return;
    this.isLoading = true;
    this.stationService.findAll().pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (stations) => {
        this.stations = stations;
        if (stations.length) this.selectStation(String(stations[0].id));
        else this.fuelKpis = { fuelCollectedAmountMad: 0, volumeLiters: 0, transactionCount: 0, hourlySales: [], salesBreakdown: [] };
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage = error.status === 403
          ? 'Vous n’êtes pas autorisé à consulter ces stations.'
          : 'Impossible de charger les données des stations.';
      }
    });
  }

  private loadFuelKpis(stationId: number): void {
    const today = new Date();
    const from = this.toLocalDate(new Date(today.getFullYear(), today.getMonth(), 1));
    const to = this.toLocalDate(new Date(today.getFullYear(), today.getMonth(), today.getDate() + 1));
    this.kpisLoading = true;
    this.kpisError = '';
    this.fuelKpis = null;
    this.dashboardService.getFuelKpis(stationId, from, to).pipe(finalize(() => { if (stationId === this.selectedStationId) this.kpisLoading = false; })).subscribe({
      next: kpis => { if (stationId === this.selectedStationId) this.fuelKpis = kpis; },
      error: (error: unknown) => { if (stationId !== this.selectedStationId) return;
        this.fuelKpis = null;
        if (error instanceof DashboardContractError) {
          this.kpisError = `Réponse KPI incompatible : ${error.message}`;
          return;
        }
        const httpError = error as HttpErrorResponse;
        this.kpisError = httpError.status === 403
          ? 'Vous n’êtes pas autorisé à consulter les indicateurs de cette station.'
          : `Impossible de charger les indicateurs carburant (HTTP ${httpError.status || 'indisponible'}).`;
      }
    });
  }

  private toLocalDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
