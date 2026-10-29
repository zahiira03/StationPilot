import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize } from 'rxjs';

import { PumpRequest } from '../../models/pump.model';
import { PumpService } from '../../services/pump.service';

@Component({
  selector: 'app-pump-form',
  imports: [ReactiveFormsModule],
  templateUrl: './pump-form.html',
  styleUrl: './pump-form.scss'
})
export class PumpForm implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly pumpService = inject(PumpService);

  stationId: number | null = null;
  pumpId: number | null = null;
  isLoading = false;
  isSaving = false;
  errorMessage = '';

  readonly pumpForm = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(20)]
    }),
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(100)]
    }),
    serialNumber: new FormControl('', {
      nonNullable: true,
      validators: [Validators.pattern(/^[A-Za-z0-9]{8,16}$/)]
    }),
    islandCode: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(50)]
    })
  });

  get isEditMode(): boolean {
    return this.pumpId !== null;
  }

  ngOnInit(): void {
    this.stationId = this.parseId('stationId');
    this.pumpId = this.parseId('pumpId', false);

    if (this.stationId === null) {
      this.errorMessage = 'La station est invalide.';
      return;
    }

    if (this.pumpId !== null) {
      this.loadPump(this.pumpId);
    }
  }

  submit(): void {
    if (this.pumpForm.invalid || this.stationId === null) {
      this.pumpForm.markAllAsTouched();
      return;
    }

    const value = this.pumpForm.getRawValue();
    const request: PumpRequest = {
      code: value.code.trim(),
      name: value.name.trim() || null,
      serialNumber: value.serialNumber.trim() || null,
      islandCode: value.islandCode.trim(),
      stationId: this.stationId
    };

    this.isSaving = true;
    this.errorMessage = '';

    const operation = this.pumpId === null
      ? this.pumpService.create(request)
      : this.pumpService.update(this.pumpId, request);

    operation.pipe(finalize(() => this.isSaving = false)).subscribe({
      next: () => this.goBack(),
      error: (error: HttpErrorResponse) => {
        this.errorMessage = error.status === 409
          ? 'Le code ou le numéro de série existe déjà.'
          : 'Impossible d’enregistrer la pompe.';
      }
    });
  }

  goBack(): void {
    if (this.stationId !== null) {
      void this.router.navigate([
        '/stations', this.stationId, 'pumps'
      ]);
    }
  }

  private loadPump(pumpId: number): void {
    this.isLoading = true;
    this.pumpService.findById(pumpId)
      .pipe(finalize(() => this.isLoading = false))
      .subscribe({
        next: (pump) => this.pumpForm.patchValue({
          code: pump.code,
          name: pump.name ?? '',
          serialNumber: pump.serialNumber ?? '',
          islandCode: pump.islandCode
        }),
        error: () => this.errorMessage =
          'Impossible de charger la pompe.'
      });
  }

  private parseId(name: string, required = true): number | null {
    const raw = this.route.snapshot.paramMap.get(name);
    if (!raw && !required) return null;
    const value = Number(raw);
    return Number.isInteger(value) && value > 0 ? value : null;
  }
}
