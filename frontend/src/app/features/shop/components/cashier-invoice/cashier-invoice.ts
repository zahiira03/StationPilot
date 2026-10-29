import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { LucideBanknote, LucideCheck, LucideCreditCard, LucideFuel, LucideMinus, LucidePackageOpen, LucidePlus, LucideReceiptText, LucideSmartphone, LucideTrash2, LucideWallet, LucideX } from '@lucide/angular';
import { FuelTransaction, PaymentMethod } from '../../../fuel-transactions/models/fuel-transaction.model';
import { ShopItem, ShopSale } from '../../models/shop.model';

@Component({
  selector: 'app-cashier-invoice',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, LucideBanknote, LucideCheck, LucideCreditCard, LucideFuel, LucideMinus, LucidePackageOpen, LucidePlus, LucideReceiptText, LucideSmartphone, LucideTrash2, LucideWallet, LucideX],
  templateUrl: './cashier-invoice.html',
  styleUrl: './cashier-invoice.scss'
})
export class CashierInvoice {
  @Input() selectedFuel: FuelTransaction | null = null;
  @Input() historicalSale: ShopSale | null = null;
  @Input() historyMode = false;
  @Input() cartLines: { item: ShopItem; quantity: number }[] = [];
  @Input() total = 0;
  @Input() sessionOpen = false;
  @Input() isSubmitting = false;
  @Input({ required: true }) paymentForm!: FormGroup<{
    paymentMethod: FormControl<PaymentMethod>;
    receivedAmount: FormControl<number | null>;
    externalReference: FormControl<string>;
  }>;
  @Output() paymentRequested = new EventEmitter<void>();
  @Output() methodChanged = new EventEmitter<PaymentMethod>();
  @Output() itemAdded = new EventEmitter<ShopItem>();
  @Output() itemDecremented = new EventEmitter<number>();
  @Output() itemRemoved = new EventEmitter<number>();
  @Output() cartCleared = new EventEmitter<void>();
  @Output() selectionDismissed = new EventEmitter<void>();

  get hasSelection(): boolean {
    return this.historyMode ? !!this.historicalSale : !!this.selectedFuel || this.cartLines.length > 0;
  }
  get itemCount(): number { return this.cartLines.reduce((sum, line) => sum + line.quantity, 0); }
  get paymentTotal(): number {
    return this.selectedFuel ? Math.max(0, (this.selectedFuel.amount ?? 0) - (this.selectedFuel.amountPaid ?? 0)) : this.total;
  }
  get changeGiven(): number { return Math.max(0, (this.paymentForm.controls.receivedAmount.value ?? 0) - this.paymentTotal); }
  productImageUrl(item: ShopItem, size: number): string | null {
    return item.imageSecureUrl?.replace('/upload/', `/upload/f_auto,q_auto,c_limit,w_${size},h_${size}/`) ?? null;
  }
}
