import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { LucideBuilding2, LucideFuel, LucideShieldCheck, LucideUsers, LucideWarehouse } from '@lucide/angular';
import { finalize } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';
import { CashierHistory } from '../../components/cashier-history/cashier-history';

@Component({
  selector: 'app-dashboard',
  imports: [LucideBuilding2, LucideFuel, LucideShieldCheck, LucideUsers, LucideWarehouse, CashierHistory],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly tokenStorage = inject(TokenStorageService);

  readonly user = this.tokenStorage.getCurrentUser();
  stations: Station[] = [];
  isLoading = false;
  errorMessage = '';

  get isAdmin(): boolean { return this.user?.roles.includes('ADMIN') ?? false; }
  get isCashier(): boolean { return this.user?.roles.includes('CASHIER') ?? false; }
  get roleLabel(): string {
    return this.isAdmin ? 'Administrateur' : this.user?.roles.includes('OPERATOR') ? 'Opérateur' : 'Caissier';
  }
  get stationCount(): number { return this.stations.length; }
  get totalTankCount(): number { return this.stations.reduce((total, station) => total + station.tankCount, 0); }
  get totalPumpCount(): number { return this.stations.reduce((total, station) => total + station.pumpCount, 0); }
  get totalUserCount(): number { return this.stations.reduce((total, station) => total + station.userCount, 0); }

  ngOnInit(): void {
    if (!this.isAdmin) return;
    this.isLoading = true;
    this.stationService.findAll().pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (stations) => this.stations = stations,
      error: (error: HttpErrorResponse) => {
        this.errorMessage = error.status === 403
          ? 'Vous n’êtes pas autorisé à consulter ces stations.'
          : 'Impossible de charger les données des stations.';
      }
    });
  }
}
