import { HttpErrorResponse } from '@angular/common/http';
import { DecimalPipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  LucideAlertTriangle, LucideBan, LucideCheck, LucideDroplets, LucideFuel,
  LucidePlay, LucideRefreshCw
} from '@lucide/angular';
import { finalize, forkJoin, of, switchMap } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { Nozzle } from '../../../nozzles/models/nozzle.model';
import { NozzleService } from '../../../nozzles/services/nozzle.service';
import { PumpSummary } from '../../../pumps/models/pump.model';
import { PumpService } from '../../../pumps/services/pump.service';
import { FuelTransaction, TransactionType } from '../../models/fuel-transaction.model';
import { FuelTransactionService } from '../../services/fuel-transaction.service';

interface PumpNozzles extends PumpSummary { islandCode: string; nozzles: Nozzle[]; }
interface ApiError { message?: string; }

@Component({
  selector: 'app-fuel-distribution',
  imports: [
    ReactiveFormsModule, DecimalPipe, LucideAlertTriangle, LucideBan, LucideCheck,
    LucideDroplets, LucideFuel, LucidePlay, LucideRefreshCw
  ],
  templateUrl: './fuel-distribution.html',
  styleUrl: './fuel-distribution.scss'
})
export class FuelDistribution implements OnInit {
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly pumpService = inject(PumpService);
  private readonly nozzleService = inject(NozzleService);
  private readonly transactionService = inject(FuelTransactionService);

  readonly user = this.tokenStorage.getCurrentUser();
  readonly requestForm = new FormGroup({
    transactionType: new FormControl<TransactionType>('AMOUNT', { nonNullable: true }),
    requestedValue: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)])
  });
  readonly completionForm = new FormGroup({
    actualVolume: new FormControl<number | null>(null, [Validators.required, Validators.min(0.001)]),
    incidentReason: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(500)] })
  });

  pumps: PumpNozzles[] = [];
  history: FuelTransaction[] = [];
  selectedNozzle: Nozzle | null = null;
  activeTransaction: FuelTransaction | null = null;
  isLoading = true;
  isSubmitting = false;
  errorMessage = '';
  stockWarning = '';
  private operationKey = '';

  get stationId(): number | null { return this.user?.stationId ?? null; }
  get availableNozzleCount(): number {
    return this.pumps.flatMap((pump) => pump.nozzles).filter((nozzle) => nozzle.nozzleStatus === 'IDLE').length;
  }
  get requestedValueLabel(): string {
    return this.requestForm.controls.transactionType.value === 'AMOUNT' ? 'Montant demandé (DH)' : 'Volume demandé (L)';
  }
  get estimatedValue(): number | null {
    const value = this.requestForm.controls.requestedValue.value;
    if (!value || !this.selectedNozzle) return null;
    return this.requestForm.controls.transactionType.value === 'AMOUNT'
      ? value / this.selectedNozzle.gradePricePerLiter
      : value * this.selectedNozzle.gradePricePerLiter;
  }

  ngOnInit(): void { this.loadData(); }

  loadData(): void {
    if (this.stationId === null) return;
    this.isLoading = true;
    this.errorMessage = '';
    this.pumpService.findAllByStation(this.stationId).pipe(
      switchMap((islands) => {
        const pumps = islands.flatMap((island) => island.pumps.map((pump) => ({ ...pump, islandCode: island.islandCode })));
        if (pumps.length === 0) return of([] as PumpNozzles[]);
        return forkJoin(pumps.map((pump) => this.nozzleService.findAllByPump(pump.id).pipe(
          switchMap((summaries) => summaries.length === 0
            ? of({ ...pump, nozzles: [] } as PumpNozzles)
            : forkJoin(summaries.map((summary) => this.nozzleService.findById(summary.id))).pipe(
                switchMap((nozzles) => of({ ...pump, nozzles } as PumpNozzles))
              ))
        )));
      }),
      switchMap((pumps) => {
        this.pumps = pumps;
        return this.transactionService.findAllByStation(this.stationId!, 0, 12);
      }),
      finalize(() => this.isLoading = false)
    ).subscribe({
      next: (page) => {
        this.history = page.content;
        this.activeTransaction = page.content.find((item) => item.transactionStatus === 'CREATED' || item.transactionStatus === 'DISPENSING') ?? null;
        if (this.activeTransaction?.transactionStatus === 'DISPENSING') {
          this.completionForm.controls.actualVolume.setValue(this.activeTransaction.authorizedVolume);
        }
      },
      error: () => this.errorMessage = 'Impossible de charger les pompes et les distributions.'
    });
  }

  selectNozzle(nozzle: Nozzle): void {
    if (nozzle.nozzleStatus !== 'IDLE' || this.activeTransaction) return;
    this.selectedNozzle = nozzle;
    this.stockWarning = '';
    this.errorMessage = '';
    this.operationKey = crypto.randomUUID();
  }

  changeRequestType(type: TransactionType): void {
    this.requestForm.controls.transactionType.setValue(type);
    this.requestForm.controls.requestedValue.reset();
    this.stockWarning = '';
  }

  createTransaction(acceptMaximumAvailable = false): void {
    if (this.requestForm.invalid || !this.selectedNozzle) {
      this.requestForm.markAllAsTouched();
      return;
    }
    const type = this.requestForm.controls.transactionType.value;
    const value = this.requestForm.controls.requestedValue.value!;
    this.runAction(this.transactionService.create({
      nozzleId: this.selectedNozzle.id,
      transactionType: type,
      requestedVolume: type === 'VOLUME' ? value : null,
      requestedAmount: type === 'AMOUNT' ? value : null,
      acceptMaximumAvailable,
      operationKey: this.operationKey || crypto.randomUUID()
    }), (transaction) => {
      this.activeTransaction = transaction;
      this.stockWarning = '';
      this.history = [transaction, ...this.history.filter((item) => item.id !== transaction.id)];
    }, true);
  }

  startDistribution(): void {
    if (!this.activeTransaction) return;
    this.runAction(this.transactionService.start(this.activeTransaction.id), (transaction) => {
      this.activeTransaction = transaction;
      this.completionForm.controls.actualVolume.setValue(transaction.authorizedVolume);
    });
  }

  completeDistribution(): void {
    if (!this.activeTransaction || this.completionForm.invalid) {
      this.completionForm.markAllAsTouched();
      return;
    }
    this.runAction(this.transactionService.complete(
      this.activeTransaction.id,
      this.completionForm.controls.actualVolume.value!,
      this.completionForm.controls.incidentReason.value
    ), (transaction) => {
      this.history = [transaction, ...this.history.filter((item) => item.id !== transaction.id)];
      this.activeTransaction = null;
      this.selectedNozzle = null;
      this.requestForm.reset({ transactionType: 'AMOUNT', requestedValue: null });
      this.completionForm.reset({ actualVolume: null, incidentReason: '' });
      this.loadData();
    });
  }

  cancelCreated(): void {
    if (!this.activeTransaction || !confirm('Annuler cette demande avant distribution ?')) return;
    this.runAction(this.transactionService.cancel(this.activeTransaction.id, 'Annulation par l’opérateur avant distribution'), (transaction) => {
      this.history = [transaction, ...this.history.filter((item) => item.id !== transaction.id)];
      this.activeTransaction = null;
      this.selectedNozzle = null;
    });
  }

  statusLabel(status: FuelTransaction['transactionStatus']): string {
    return ({ CREATED: 'Prête', DISPENSING: 'En distribution', DISPENSED: 'Distribuée', CANCELLED: 'Annulée' })[status];
  }

  private runAction(
    request: ReturnType<FuelTransactionService['start']>,
    onSuccess: (transaction: FuelTransaction) => void,
    detectStock = false
  ): void {
    this.isSubmitting = true;
    this.errorMessage = '';
    request.pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: onSuccess,
      error: (error: HttpErrorResponse) => {
        const message = (error.error as ApiError | null)?.message || 'L’opération n’a pas pu être terminée.';
        if (detectStock && error.status === 409) this.stockWarning = message;
        else this.errorMessage = message;
      }
    });
  }
}
