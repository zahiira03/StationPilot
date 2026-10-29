import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  inject,
  OnInit
} from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import {
  ActivatedRoute,
  Router
} from '@angular/router';
import { finalize } from 'rxjs';

import { StationRequest } from '../../models/station-request.model';
import { StationService } from '../../services/station.service';

@Component({
  selector: 'app-station-form',
  imports: [ReactiveFormsModule],
  templateUrl: './station-form.html',
  styleUrl: './station-form.scss'
})
export class StationForm implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  stationId: number | null = null;
  isLoading = false;
  isSaving = false;
  errorMessage = '';

  readonly stationForm = new FormGroup({
    code: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.maxLength(50)
      ]
    }),
    name: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.maxLength(150)
      ]
    }),
    address: new FormGroup({
      street: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.maxLength(150)
        ]
      }),
      city: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.maxLength(100)
        ]
      }),
      country: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.maxLength(100)
        ]
      })
    })
  });

  get isEditMode(): boolean {
    return this.stationId !== null;
  }

  ngOnInit(): void {
    const stationIdParameter =
      this.route.snapshot.paramMap.get('stationId');

    if (!stationIdParameter) {
      return;
    }

    const parsedStationId = Number(stationIdParameter);

    if (
      !Number.isInteger(parsedStationId) ||
      parsedStationId <= 0
    ) {
      this.errorMessage =
        'L’identifiant de la station est invalide.';
      return;
    }

    this.stationId = parsedStationId;
    this.loadStation(parsedStationId);
  }

  submit(): void {
    if (this.stationForm.invalid) {
      this.stationForm.markAllAsTouched();
      return;
    }

    const request: StationRequest =
      this.stationForm.getRawValue();

    this.isSaving = true;
    this.errorMessage = '';

    const operation = this.stationId === null
      ? this.stationService.create(request)
      : this.stationService.update(
          this.stationId,
          request
        );

    operation
      .pipe(
        finalize(() => {
          this.isSaving = false;
        })
      )
      .subscribe({
        next: () => {
          void this.router.navigate(['/stations']);
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 409) {
            this.errorMessage =
              'Une station utilise déjà ce code.';
            return;
          }

          if (error.status === 403) {
            this.errorMessage =
              'Vous n’êtes pas autorisé à modifier les stations.';
            return;
          }

          if (error.status === 400) {
            this.errorMessage =
              'Les informations envoyées sont invalides.';
            return;
          }

          this.errorMessage =
            'Une erreur est survenue. Veuillez réessayer.';
        }
      });
  }

  cancel(): void {
    void this.router.navigate(['/stations']);
  }

  private loadStation(stationId: number): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.stationService
      .findById(stationId)
      .pipe(
        finalize(() => {
          this.isLoading = false;
        })
      )
      .subscribe({
        next: (station) => {
          this.stationForm.patchValue({
            code: station.code,
            name: station.name,
            address: station.address
          });
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 404) {
            this.errorMessage =
              'La station demandée est introuvable.';
            return;
          }

          if (error.status === 403) {
            this.errorMessage =
              'Vous n’êtes pas autorisé à consulter cette station.';
            return;
          }

          this.errorMessage =
            'Impossible de charger la station.';
        }
      });
  }
}