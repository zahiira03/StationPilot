import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { Station } from '../../models/station.model';
import { StationService } from '../../services/station.service';

@Component({
  selector: 'app-station-list',
  imports: [RouterLink],
  templateUrl: './station-list.html',
  styleUrl: './station-list.scss'
})
export class StationList implements OnInit {
  private readonly stationService = inject(StationService);

  stations: Station[] = [];
  isLoading = true;
  processingStationId: number | null = null;
  errorMessage = '';

  ngOnInit(): void {
    this.loadStations();
  }

  loadStations(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.stationService
      .findAll()
      .pipe(
        finalize(() => {
          this.isLoading = false;
        })
      )
      .subscribe({
        next: (stations) => {
          this.stations = stations;
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 403) {
            this.errorMessage =
              'Vous n’êtes pas autorisé à consulter les stations.';
            return;
          }

          this.errorMessage =
            'Impossible de charger les stations. Réessayez plus tard.';
        }
      });
  }

  deleteStation(station: Station): void {
    const confirmed = window.confirm(
      `Supprimer la station ${station.code} ?`
    );

    if (!confirmed) {
      return;
    }

    this.processingStationId = station.id;
    this.errorMessage = '';

    this.stationService
      .delete(station.id)
      .pipe(
        finalize(() => {
          this.processingStationId = null;
        })
      )
      .subscribe({
        next: () => {
          this.loadStations();
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage = error.status === 409
            ? 'Cette station contient encore des équipements ou des utilisateurs.'
            : 'Impossible de supprimer la station.';
        }
      });
  }
}
