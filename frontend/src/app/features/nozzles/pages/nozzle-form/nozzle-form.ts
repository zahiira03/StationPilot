import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';

import { Grade } from '../../../grades/models/grade.model';
import { GradeService } from '../../../grades/services/grade.service';
import { NozzleRequest } from '../../models/nozzle.model';
import { NozzleService } from '../../services/nozzle.service';

@Component({
  selector: 'app-nozzle-form',
  imports: [ReactiveFormsModule],
  templateUrl: './nozzle-form.html',
  styleUrl: './nozzle-form.scss'
})
export class NozzleForm implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly nozzleService = inject(NozzleService);
  private readonly gradeService = inject(GradeService);

  stationId: number | null = null;
  pumpId: number | null = null;
  nozzleId: number | null = null;
  grades: Grade[] = [];
  isLoading = true;
  isSaving = false;
  errorMessage = '';

  readonly nozzleForm = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(20)]
    }),
    serialNumber: new FormControl('', {
      nonNullable: true,
      validators: [Validators.pattern(/^[A-Za-z0-9]{8,16}$/)]
    }),
    flowRate: new FormControl<number | null>(null, {
      validators: [Validators.required, Validators.min(0.01)]
    }),
    gradeId: new FormControl<number | null>(null, {
      validators: [Validators.required, Validators.min(1)]
    })
  });

  get isEditMode(): boolean {
    return this.nozzleId !== null;
  }

  ngOnInit(): void {
    this.stationId = this.parseId('stationId');
    this.pumpId = this.parseId('pumpId');
    this.nozzleId = this.parseId('nozzleId', false);

    if (this.stationId === null || this.pumpId === null) {
      this.isLoading = false;
      this.errorMessage = 'La station ou la pompe est invalide.';
      return;
    }

    const gradesRequest = this.gradeService.findAllByStation(this.stationId);

    if (this.nozzleId === null) {
      gradesRequest.pipe(finalize(() => this.isLoading = false)).subscribe({
        next: (grades) => this.grades = grades,
        error: () => this.errorMessage =
          'Impossible de charger les grades de la station.'
      });
      return;
    }

    forkJoin({
      grades: gradesRequest,
      nozzle: this.nozzleService.findById(this.nozzleId)
    }).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: ({ grades, nozzle }) => {
        this.grades = grades;
        this.nozzleForm.patchValue({
          code: nozzle.code,
          serialNumber: nozzle.serialNumber ?? '',
          flowRate: nozzle.flowRate,
          gradeId: nozzle.gradeId
        });
      },
      error: () => this.errorMessage =
        'Impossible de charger les données du nozzle.'
    });
  }

  submit(): void {
    if (this.nozzleForm.invalid || this.pumpId === null) {
      this.nozzleForm.markAllAsTouched();
      return;
    }

    const value = this.nozzleForm.getRawValue();
    if (value.flowRate === null || value.gradeId === null) return;

    const request: NozzleRequest = {
      code: value.code.trim(),
      serialNumber: value.serialNumber.trim() || null,
      flowRate: value.flowRate,
      pumpId: this.pumpId,
      gradeId: value.gradeId
    };

    this.isSaving = true;
    this.errorMessage = '';
    const operation = this.nozzleId === null
      ? this.nozzleService.create(request)
      : this.nozzleService.update(this.nozzleId, request);

    operation.pipe(finalize(() => this.isSaving = false)).subscribe({
      next: () => this.goBack(),
      error: (error: HttpErrorResponse) => {
        this.errorMessage = error.status === 409
          ? 'Le code ou le numéro de série existe déjà.'
          : error.status === 400
            ? 'Le grade sélectionné doit appartenir à la station de la pompe.'
            : 'Impossible d’enregistrer le nozzle.';
      }
    });
  }

  goBack(): void {
    if (this.stationId !== null && this.pumpId !== null) {
      void this.router.navigate([
        '/stations', this.stationId,
        'pumps', this.pumpId, 'nozzles'
      ]);
    }
  }

  private parseId(name: string, required = true): number | null {
    const raw = this.route.snapshot.paramMap.get(name);
    if (!raw && !required) return null;
    const value = Number(raw);
    return Number.isInteger(value) && value > 0 ? value : null;
  }
}
