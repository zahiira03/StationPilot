import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  LucideAlertTriangle, LucideBanknote, LucideCheck, LucideCreditCard,
  LucideFuel, LucideRefreshCw, LucideSmartphone, LucideWallet
} from '@lucide/angular';
import { finalize } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import {
  CashRegisterSession, FuelTransaction, PaymentMethod
} from '../../models/fuel-transaction.model';
import { CashRegisterSessionService } from '../../services/cash-register-session.service';
import { FuelTransactionService } from '../../services/fuel-transaction.service';

interface ApiError { message?: string; }

@Component({
  selector: 'app-fuel-payment',
  imports: [
    DecimalPipe, ReactiveFormsModule, LucideAlertTriangle, LucideBanknote,
    LucideCheck, LucideCreditCard, LucideFuel, LucideRefreshCw,
    LucideSmartphone, LucideWallet
  ],
  templateUrl: './fuel-payment.html',
  styleUrl: './fuel-payment.scss'
})
export class FuelPayment implements OnInit {
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly transactionService = inject(FuelTransactionService);
  private readonly registerService = inject(CashRegisterSessionService);

  readonly user = this.tokenStorage.getCurrentUser();
  readonly openingForm = new FormGroup({
    openingBalance: new FormControl<number | null>(null, [Validators.required, Validators.min(0)])
  });
  readonly paymentForm = new FormGroup({
    paymentMethod: new FormControl<PaymentMethod>('CASH', { nonNullable: true }),
    amount: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
    cashReceived: new FormControl<number | null>(null),
    externalReference: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(100)] })
  });

  session: CashRegisterSession | null = null;
  transactions: FuelTransaction[] = [];
  selected: FuelTransaction | null = null;
  isLoading = true;
  isSubmitting = false;
  errorMessage = '';
  successMessage = '';

  get stationId(): number | null { return this.user?.stationId ?? null; }
  get remainingAmount(): number {
    if (!this.selected?.amount) return 0;
    return Math.max(0, this.selected.amount - (this.selected.amountPaid ?? 0));
  }
  get changeGiven(): number {
    const received = this.paymentForm.controls.cashReceived.value ?? 0;
    const amount = this.paymentForm.controls.amount.value ?? 0;
    return Math.max(0, received - amount);
  }

  ngOnInit(): void { this.load(); }

  load(): void {
    if (this.stationId === null) return;
    this.isLoading = true;
    this.errorMessage = '';
    this.registerService.findCurrent().subscribe({
      next: (session) => this.session = session,
      error: (error: HttpErrorResponse) => {
        if (error.status !== 409) this.errorMessage = 'Impossible de vérifier la session de caisse.';
        this.session = null;
      }
    });
    this.transactionService.findAllByStation(this.stationId, 0, 50)
      .pipe(finalize(() => this.isLoading = false))
      .subscribe({
        next: (page) => {
          this.transactions = page.content.filter((transaction) =>
            transaction.transactionStatus === 'DISPENSED' &&
            transaction.saleStatus !== 'PAID' && transaction.saleStatus !== 'UNPAID'
          );
          if (this.selected) {
            this.selected = this.transactions.find((item) => item.id === this.selected?.id) ?? null;
          }
        },
        error: () => this.errorMessage = 'Impossible de charger les distributions à encaisser.'
      });
  }

  openSession(): void {
    if (this.openingForm.invalid) { this.openingForm.markAllAsTouched(); return; }
    this.execute(this.registerService.open(this.openingForm.controls.openingBalance.value!), (session) => {
      this.session = session;
      this.successMessage = 'Session de caisse ouverte.';
    });
  }

  selectTransaction(transaction: FuelTransaction): void {
    this.selected = transaction;
    this.successMessage = '';
    this.errorMessage = '';
    this.paymentForm.reset({
      paymentMethod: 'CASH', amount: Math.max(0, (transaction.amount ?? 0) - (transaction.amountPaid ?? 0)),
      cashReceived: null, externalReference: ''
    });
  }

  chooseMethod(method: PaymentMethod): void {
    this.paymentForm.controls.paymentMethod.setValue(method);
    this.paymentForm.controls.cashReceived.reset();
    this.paymentForm.controls.externalReference.reset();
  }

  submitPayment(): void {
    if (!this.selected || this.paymentForm.invalid || !this.session) {
      this.paymentForm.markAllAsTouched();
      return;
    }
    const value = this.paymentForm.getRawValue();
    if (value.paymentMethod === 'CASH' && (value.cashReceived ?? 0) < value.amount!) {
      this.errorMessage = 'Le montant reçu doit couvrir le paiement appliqué.';
      return;
    }
    if (value.paymentMethod !== 'CASH' && !value.externalReference.trim()) {
      this.errorMessage = 'La référence externe est obligatoire pour ce moyen de paiement.';
      return;
    }
    this.execute(this.transactionService.pay(this.selected.id, {
      paymentMethod: value.paymentMethod,
      amount: value.amount!,
      status: 'COMPLETED',
      cashReceived: value.paymentMethod === 'CASH' ? value.cashReceived : null,
      externalReference: value.paymentMethod === 'CASH' ? null : value.externalReference.trim(),
      failureReason: null,
      operationKey: crypto.randomUUID()
    }), (sale) => {
      this.selected = { ...this.selected!, amountPaid: sale.amountPaid, saleStatus: sale.status };
      this.successMessage = sale.status === 'PAID' ? 'Paiement terminé.' : 'Paiement partiel enregistré.';
      this.load();
    });
  }

  recordFailure(): void {
    if (!this.selected || !this.session) return;
    const reason = prompt('Motif de l’échec du paiement :')?.trim();
    if (!reason) return;
    const value = this.paymentForm.getRawValue();
    const amount = value.amount ?? this.remainingAmount;
    this.execute(this.transactionService.pay(this.selected.id, {
      paymentMethod: value.paymentMethod, amount, status: 'FAILED', cashReceived: null,
      externalReference: null, failureReason: reason, operationKey: crypto.randomUUID()
    }), () => this.successMessage = 'Tentative échouée enregistrée.');
  }

  reportUnpaid(): void {
    if (!this.selected) return;
    const reason = prompt('Motif du signalement d’impayé :')?.trim();
    if (!reason) return;
    this.execute(this.transactionService.reportUnpaid(this.selected.id, reason), () => {
      this.successMessage = 'Impayé signalé. Une confirmation administrateur est nécessaire.';
    });
  }

  private execute<T>(request: import('rxjs').Observable<T>, onSuccess: (value: T) => void): void {
    this.isSubmitting = true;
    this.errorMessage = '';
    request.pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: onSuccess,
      error: (error: HttpErrorResponse) => {
        this.errorMessage = (error.error as ApiError | null)?.message || 'L’opération a échoué.';
      }
    });
  }
}
