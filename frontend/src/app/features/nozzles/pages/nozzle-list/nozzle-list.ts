import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import {
  NozzleStatus,
  NozzleSummary
} from '../../models/nozzle.model';
import { NozzleService } from '../../services/nozzle.service';

@Component({
  selector: 'app-nozzle-list',
  imports: [RouterLink],
  templateUrl: './nozzle-list.html',
  styleUrl: './nozzle-list.scss'
})
export class NozzleList implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly nozzleService = inject(NozzleService);

  readonly statuses: NozzleStatus[] = [
    'IDLE', 'FUELLING', 'OUT_OF_SERVICE'
  ];

  stationId: number | null = null;
  pumpId: number | null = null;
  nozzles: NozzleSummary[] = [];
  isLoading = true;
  processingNozzleId: number | null = null;
  errorMessage = '';

  ngOnInit(): void {
    this.stationId = this.parseId('stationId');
    this.pumpId = this.parseId('pumpId');
    if (this.stationId === null || this.pumpId === null) {
      this.isLoading = false;
      this.errorMessage = 'La station ou la pompe est invalide.';
      return;
    }
    this.loadNozzles();
  }

  loadNozzles(): void {
    if (this.pumpId === null) return;
    this.isLoading = true;
    this.errorMessage = '';
    this.nozzleService.findAllByPump(this.pumpId)
      .pipe(finalize(() => this.isLoading = false))
      .subscribe({
        next: (nozzles) => this.nozzles = nozzles,
        error: () => this.errorMessage =
          'Impossible de charger les nozzles.'
      });
  }

  changeStatus(nozzle: NozzleSummary, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const status = select.value as NozzleStatus;
    if (status === nozzle.nozzleStatus) return;
    this.processingNozzleId = nozzle.id;
    this.nozzleService.changeStatus(nozzle.id, status)
      .pipe(finalize(() => this.processingNozzleId = null))
      .subscribe({
        next: () => nozzle.nozzleStatus = status,
        error: () => {
          select.value = nozzle.nozzleStatus;
          this.errorMessage = 'Impossible de modifier le statut.';
        }
      });
  }

  deleteNozzle(nozzle: NozzleSummary): void {
    if (!window.confirm(`Supprimer le nozzle ${nozzle.code} ?`)) return;
    this.processingNozzleId = nozzle.id;
    this.nozzleService.delete(nozzle.id)
      .pipe(finalize(() => this.processingNozzleId = null))
      .subscribe({
        next: () => this.loadNozzles(),
        error: (error: HttpErrorResponse) => this.errorMessage =
          error.status === 409
            ? 'Ce nozzle est utilisé et ne peut pas être supprimé.'
            : 'Impossible de supprimer le nozzle.'
      });
  }

  statusLabel(status: NozzleStatus): string {
    return {
      IDLE: 'Disponible',
      FUELLING: 'En distribution',
      OUT_OF_SERVICE: 'Hors service'
    }[status];
  }

  private parseId(name: string): number | null {
    const value = Number(this.route.snapshot.paramMap.get(name));
    return Number.isInteger(value) && value > 0 ? value : null;
  }
}
