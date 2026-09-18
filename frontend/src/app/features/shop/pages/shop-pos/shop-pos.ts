import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, inject, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideBanknote, LucideCreditCard, LucideMinus, LucidePackageOpen, LucidePlus, LucideRefreshCw, LucideSearch, LucideShoppingCart, LucideSmartphone, LucideTrash2, LucideWallet } from '@lucide/angular';
import { finalize, switchMap } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { CashRegisterSession, PaymentMethod } from '../../../fuel-transactions/models/fuel-transaction.model';
import { CashRegisterSessionService } from '../../../fuel-transactions/services/cash-register-session.service';
import { ShopItem, ShopItemCategory, ShopSale } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';

interface CartLine { item: ShopItem; quantity: number; }
interface ApiError { message?: string; }

@Component({
  selector: 'app-shop-pos',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, RouterLink, LucideBanknote, LucideCreditCard, LucideMinus, LucidePackageOpen, LucidePlus, LucideRefreshCw, LucideSearch, LucideShoppingCart, LucideSmartphone, LucideTrash2, LucideWallet],
  templateUrl: './shop-pos.html',
  styleUrl: './shop-pos.scss'
})
export class ShopPos implements OnInit, OnDestroy {
  @ViewChild('productSearch') private productSearch?: ElementRef<HTMLInputElement>;
  private confirmationTimer?: ReturnType<typeof setTimeout>;
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly shopService = inject(ShopService);
  private readonly registerService = inject(CashRegisterSessionService);
  readonly stationId = this.tokenStorage.getCurrentUser()?.stationId ?? null;
  readonly openingForm = new FormGroup({ openingBalance: new FormControl<number | null>(null, [Validators.required, Validators.min(0)]) });
  readonly paymentForm = new FormGroup({
    paymentMethod: new FormControl<PaymentMethod>('CASH', { nonNullable: true }),
    receivedAmount: new FormControl<number | null>(null),
    externalReference: new FormControl('', { nonNullable: true })
  });
  session: CashRegisterSession | null = null;
  items: ShopItem[] = [];
  cart = new Map<number, CartLine>();
  search = '';
  isLoading = true;
  isSubmitting = false;
  errorMessage = '';
  completedSale: ShopSale | null = null;
  selectedCategory: ShopItemCategory | 'ALL' = 'ALL';
  readonly categories: { value: ShopItemCategory | 'ALL'; label: string }[] = [
    { value: 'ALL', label: 'Tous les produits' },
    { value: 'BEVERAGES', label: 'Boissons' },
    { value: 'SNACKS', label: 'Snacks' },
    { value: 'CAR_CARE', label: 'Entretien automobile' },
    { value: 'OILS_AND_FLUIDS', label: 'Huiles et fluides' },
    { value: 'ACCESSORIES', label: 'Accessoires' },
    { value: 'OTHER', label: 'Autres' }
  ];

  get filteredItems(): ShopItem[] {
    const term = this.search.trim().toLowerCase();
    return this.items.filter((item) => item.active && item.stock > 0
      && (this.selectedCategory === 'ALL' || item.category === this.selectedCategory)
      && (!term || item.name.toLowerCase().includes(term) || item.code.toLowerCase().includes(term)));
  }
  get cartLines(): CartLine[] { return [...this.cart.values()]; }
  get itemCount(): number { return this.cartLines.reduce((sum, line) => sum + line.quantity, 0); }
  get total(): number { return this.cartLines.reduce((sum, line) => sum + line.quantity * line.item.sellingPrice, 0); }
  get changeGiven(): number { return Math.max(0, (this.paymentForm.controls.receivedAmount.value ?? 0) - this.total); }
  quantityInCart(itemId: number): number { return this.cart.get(itemId)?.quantity ?? 0; }
  productInitials(item: ShopItem): string {
    return item.name.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
  }
  productImageUrl(item: ShopItem, size: 160 | 400): string | null {
    if (!item.imageSecureUrl) return null;
    return item.imageSecureUrl.replace(
      '/upload/',
      `/upload/f_auto,q_auto,c_limit,w_${size},h_${size}/`
    );
  }

  ngOnInit(): void { this.load(); }
  ngOnDestroy(): void { clearTimeout(this.confirmationTimer); }
  startNewSale(): void {
    clearTimeout(this.confirmationTimer);
    this.completedSale = null;
    this.errorMessage = '';
    this.productSearch?.nativeElement.focus();
  }
  load(): void {
    if (this.stationId === null) return;
    this.isLoading = true; this.errorMessage = '';
    this.registerService.findCurrent().subscribe({ next: (session) => this.session = session, error: () => this.session = null });
    this.shopService.findItems(this.stationId).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (page) => this.items = page.content,
      error: () => this.errorMessage = 'Impossible de charger le catalogue.'
    });
  }
  openSession(): void {
    if (this.openingForm.invalid) { this.openingForm.markAllAsTouched(); return; }
    this.isSubmitting = true;
    this.registerService.open(this.openingForm.controls.openingBalance.value!).pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: (session) => this.session = session,
      error: (error: HttpErrorResponse) => this.setError(error)
    });
  }
  add(item: ShopItem): void {
    if (this.isSubmitting) return;
    clearTimeout(this.confirmationTimer);
    this.completedSale = null;
    this.errorMessage = '';
    const line = this.cart.get(item.id);
    if (line && line.quantity >= item.stock) { this.errorMessage = `Stock maximal atteint pour ${item.name}.`; return; }
    this.cart.set(item.id, { item, quantity: (line?.quantity ?? 0) + 1 });
  }
  decrement(itemId: number): void {
    if (this.isSubmitting) return;
    const line = this.cart.get(itemId); if (!line) return;
    if (line.quantity <= 1) this.cart.delete(itemId); else this.cart.set(itemId, { ...line, quantity: line.quantity - 1 });
  }
  remove(itemId: number): void { if (!this.isSubmitting) this.cart.delete(itemId); }
  clearCart(): void { if (this.isSubmitting) return; this.cart.clear(); this.startNewSale(); }
  chooseMethod(method: PaymentMethod): void { if (!this.isSubmitting) this.paymentForm.reset({ paymentMethod: method, receivedAmount: null, externalReference: '' }); }
  checkout(): void {
    if (this.isSubmitting || !this.session || this.cart.size === 0) return;
    const payment = this.paymentForm.getRawValue();
    if (payment.paymentMethod === 'CASH' && (payment.receivedAmount ?? 0) < this.total) { this.errorMessage = 'Le montant reçu est insuffisant.'; return; }
    if (payment.paymentMethod !== 'CASH' && !payment.externalReference.trim()) { this.errorMessage = 'La référence du paiement est obligatoire.'; return; }
    const amount = payment.paymentMethod === 'CASH' ? payment.receivedAmount! : this.total;
    const soldQuantities = new Map(this.cartLines.map(line => [line.item.id, line.quantity]));
    this.isSubmitting = true; this.errorMessage = '';
    this.shopService.createSale(this.cartLines.map((line) => ({ shopItemId: line.item.id, quantity: line.quantity }))).pipe(
      switchMap((sale) => this.shopService.checkout(sale.id, [{ paymentMethod: payment.paymentMethod, amount, externalReference: payment.paymentMethod === 'CASH' ? null : payment.externalReference.trim() }])),
      finalize(() => this.isSubmitting = false)
    ).subscribe({
      next: (sale) => {
        this.items = this.items.map(item => {
          const stock = item.stock - (soldQuantities.get(item.id) ?? 0);
          return { ...item, stock, lowStock: stock <= item.minimumStock };
        });
        this.cart.clear();
        this.paymentForm.reset({ paymentMethod: 'CASH', receivedAmount: null, externalReference: '' });
        this.search = '';
        this.selectedCategory = 'ALL';
        this.completedSale = sale;
        clearTimeout(this.confirmationTimer);
        this.confirmationTimer = setTimeout(() => this.completedSale = null, 6000);
        this.productSearch?.nativeElement.focus();
      },
      error: (error: HttpErrorResponse) => this.setError(error)
    });
  }
  private setError(error: HttpErrorResponse): void { this.errorMessage = (error.error as ApiError | null)?.message || 'L’opération a échoué.'; }
}
