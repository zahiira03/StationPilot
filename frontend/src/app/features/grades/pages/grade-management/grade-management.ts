import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';

import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';
import { Grade, GradeRequest } from '../../models/grade.model';
import { GradeService } from '../../services/grade.service';

@Component({
  selector: 'app-grade-management',
  imports: [ReactiveFormsModule],
  templateUrl: './grade-management.html',
  styleUrl: './grade-management.scss'
})
export class GradeManagement implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly gradeService = inject(GradeService);

  stations: Station[] = [];
  grades: Grade[] = [];
  stationId: number | null = null;
  editingId: number | null = null;
  isLoading = true;
  isSaving = false;
  errorMessage = '';

  readonly form = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(50)] }),
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    pricePerLiter: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
    tankId: new FormControl<number | null>(null, [Validators.required, Validators.min(1)])
  });

  ngOnInit(): void {
    this.stationService.findAll().pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (stations) => {
        this.stations = stations;
        if (stations.length > 0) this.selectStation(stations[0].id);
      },
      error: () => this.errorMessage = 'Impossible de charger les stations.'
    });
  }

  onStationChange(event: Event): void {
    this.selectStation(Number((event.target as HTMLSelectElement).value));
  }

  selectStation(stationId: number): void {
    this.stationId = stationId;
    this.cancelEdit();
    this.loadGrades();
  }

  loadGrades(): void {
    if (this.stationId === null) return;
    this.isLoading = true;
    this.errorMessage = '';
    this.gradeService.findAllByStation(this.stationId).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (grades) => this.grades = grades,
      error: () => this.errorMessage = 'Impossible de charger les carburants de cette station.'
    });
  }

  edit(grade: Grade): void {
    this.editingId = grade.id;
    this.form.setValue({ code: grade.code, name: grade.name, pricePerLiter: grade.pricePerLiter, tankId: grade.tankId });
  }

  cancelEdit(): void {
    this.editingId = null;
    this.form.reset();
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    if (value.pricePerLiter === null || value.tankId === null) return;
    const request: GradeRequest = { code: value.code.trim(), name: value.name.trim(), pricePerLiter: value.pricePerLiter, tankId: value.tankId };
    this.isSaving = true;
    this.errorMessage = '';
    const operation = this.editingId === null
      ? this.gradeService.create(request)
      : this.gradeService.update(this.editingId, request);
    operation.pipe(finalize(() => this.isSaving = false)).subscribe({
      next: () => { this.cancelEdit(); this.loadGrades(); },
      error: () => this.errorMessage = 'Impossible d’enregistrer ce carburant. Vérifiez notamment la cuve choisie.'
    });
  }

  remove(grade: Grade): void {
    if (!confirm(`Supprimer le carburant « ${grade.name} » ?`)) return;
    this.gradeService.delete(grade.id).subscribe({
      next: () => this.loadGrades(),
      error: () => this.errorMessage = 'Ce carburant ne peut pas être supprimé car il est peut-être déjà utilisé.'
    });
  }
}
