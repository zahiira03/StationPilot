import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';

import {
  IslandPumps,
  PumpStatus,
  PumpSummary
} from '../../models/pump.model';
import { PumpService } from '../../services/pump.service';

@Component({
  selector: 'app-pump-list',
  imports: [RouterLink],
  templateUrl: './pump-list.html',
  styleUrl: './pump-list.scss'
})
export class PumpList implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly pumpService = inject(PumpService);
  private readonly stationService = inject(StationService);

  readonly statuses: PumpStatus[] = [
    'ACTIVE',
    'INACTIVE',
    'MAINTENANCE'
  ];

  stationId: number | null = null;
  stations: Station[] = [];
  islands: IslandPumps[] = [];
  isLoading = true;
  processingPumpId: number | null = null;
  errorMessage = '';

  get pumpCount(): number {
    return this.islands.reduce(
      (total, island) => total + island.pumps.length,
      0
    );
  }

  ngOnInit(): void {
    const stationParam = this.route.snapshot.paramMap.get('stationId');

    if (stationParam === null) {
      this.loadStations();
      return;
    }

    const stationId = Number(stationParam);

    if (!Number.isInteger(stationId) || stationId <= 0) {
      this.isLoading = false;
      this.errorMessage =
        'L’identifiant de la station est invalide.';
      return;
    }

    this.stationId = stationId;
    this.loadPumps();
  }

  loadStations(): void {
    this.stationService.findAll().subscribe({
      next: (stations) => {
        this.stations = stations;
        if (stations.length === 0) {
          this.isLoading = false;
          return;
        }
        this.stationId = stations[0].id;
        this.loadPumps();
      },
      error: () => {
        this.isLoading = false;
        this.errorMessage = 'Impossible de charger les stations.';
      }
    });
  }

  onStationChange(event: Event): void {
    this.stationId = Number((event.target as HTMLSelectElement).value);
    this.loadPumps();
  }

  loadPumps(): void {
    if (this.stationId === null) {
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.pumpService
      .findAllByStation(this.stationId)
      .pipe(
        finalize(() => {
          this.isLoading = false;
        })
      )
      .subscribe({
        next: (islands) => {
          this.islands = islands;
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage = error.status === 403
            ? 'Vous n’êtes pas autorisé à consulter ces pompes.'
            : 'Impossible de charger les pompes.';
        }
      });
  }

  changeStatus(pump: PumpSummary, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const status = select.value as PumpStatus;

    if (status === pump.pumpStatus) {
      return;
    }

    this.processingPumpId = pump.id;
    this.errorMessage = '';

    this.pumpService
      .changeStatus(pump.id, status)
      .pipe(
        finalize(() => {
          this.processingPumpId = null;
        })
      )
      .subscribe({
        next: () => {
          pump.pumpStatus = status;
        },
        error: () => {
          select.value = pump.pumpStatus;
          this.errorMessage =
            'Impossible de modifier le statut de la pompe.';
        }
      });
  }

  deletePump(pump: PumpSummary): void {
    const confirmed = window.confirm(
      `Supprimer la pompe ${pump.code} ?`
    );

    if (!confirmed) {
      return;
    }

    this.processingPumpId = pump.id;
    this.errorMessage = '';

    this.pumpService
      .delete(pump.id)
      .pipe(
        finalize(() => {
          this.processingPumpId = null;
        })
      )
      .subscribe({
        next: () => {
          this.loadPumps();
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage = error.status === 409
            ? 'Cette pompe ne peut pas être supprimée car elle est utilisée.'
            : 'Impossible de supprimer la pompe.';
        }
      });
  }

  statusLabel(status: PumpStatus): string {
    const labels: Record<PumpStatus, string> = {
      ACTIVE: 'Active',
      INACTIVE: 'Inactive',
      MAINTENANCE: 'Maintenance'
    };

    return labels[status];
  }
}
