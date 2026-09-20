import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, inject, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideCheck, LucideFuel, LucideGrid2X2, LucideList, LucideMinus, LucidePackageOpen, LucidePlus, LucideReceiptText, LucideRefreshCw, LucideSearch, LucideShoppingCart, LucideWallet, LucideX } from '@lucide/angular';
import { finalize, switchMap, Subscription } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { CashRegisterSession, FuelTransaction, PaymentMethod } from '../../../fuel-transactions/models/fuel-transaction.model';
import { FuelTransactionService } from '../../../fuel-transactions/services/fuel-transaction.service';
import { CashierHistory } from '../../../dashboard/components/cashier-history/cashier-history';
import { CashierInvoice } from '../../components/cashier-invoice/cashier-invoice';
import { CashRegisterSessionService } from '../../../fuel-transactions/services/cash-register-session.service';
import { ShopItem, ShopItemCategory, ShopSale } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';

interface CartLine { item: ShopItem; quantity: number; }
interface ApiError { message?: string; }

@Component({
  selector: 'app-shop-pos',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, CashierInvoice, CashierHistory, LucideFuel, LucideGrid2X2, LucideList, LucideMinus, LucideReceiptText, LucideCheck, LucideX, LucidePackageOpen, LucidePlus, LucideRefreshCw, LucideSearch, LucideShoppingCart, LucideWallet],
  templateUrl: './shop-pos.html',
  styleUrl: './shop-pos.scss'
})
export class ShopPos implements OnInit, OnDestroy {
  @ViewChild('productSearch') private productSearch?: ElementRef<HTMLInputElement>;
  private confirmationTimer?: ReturnType<typeof setTimeout>;
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly shopService = inject(ShopService);
  private readonly registerService = inject(CashRegisterSessionService);
  private readonly fuelService = inject(FuelTransactionService);
  private readonly route = inject(ActivatedRoute);
  private readonly requests = new Subscription();
  activeTab: 'SHOP' | 'FUEL' | 'HISTORY' = 'SHOP';
  transactions: FuelTransaction[] = [];
  selectedFuel: FuelTransaction | null = null;
  selectedHistorySale: ShopSale | null = null;
  isLoadingFuel = false;
  fuelError = '';
  fuelPage = 0;
  fuelTotalPages = 0;
  fuelTotalElements = 0;
  catalogError = '';
  sessionError = '';
  isCheckingSession = true;
  fuelSuccess = '';
  fuelSearch = '';
  fuelFilter: 'ALL' | 'PENDING' | 'PARTIAL' = 'ALL';
  fuelView: 'GRID' | 'LIST' = sessionStorage.getItem('stationpilot.fuelView') === 'LIST' ? 'LIST' : 'GRID';
  get filteredTransactions(): FuelTransaction[] {
    const term = this.fuelSearch.trim().toLowerCase();
    return this.transactions.filter(transaction => {
      const matchesFilter = this.fuelFilter === 'ALL'
        || (this.fuelFilter === 'PARTIAL' && transaction.saleStatus === 'PARTIALLY_PAID')
        || (this.fuelFilter === 'PENDING' && transaction.saleStatus !== 'PARTIALLY_PAID');
      return matchesFilter && (!term || `${transaction.pumpCode} ${transaction.nozzleCode} ${transaction.gradeName} ${transaction.id} ${transaction.saleReference ?? ''} ${transaction.operatorName ?? ''}`.toLowerCase().includes(term));
    });
  }
  fuelCount(filter: 'ALL' | 'PENDING' | 'PARTIAL'): number {
    if (filter === 'ALL') return this.transactions.length;
    return this.transactions.filter(transaction => filter === 'PARTIAL' ? transaction.saleStatus === 'PARTIALLY_PAID' : transaction.saleStatus !== 'PARTIALLY_PAID').length;
  }
  setFuelView(view: 'GRID' | 'LIST'): void {
    this.fuelView = view;
    sessionStorage.setItem('stationpilot.fuelView', view);
  }
  get remainingFuelAmount(): number {
    return Math.max(0, (this.selectedFuel?.amount ?? 0) - (this.selectedFuel?.amountPaid ?? 0));
  }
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
  catalogView: 'GRID' | 'LIST' = 'GRID';
  categories: { value: ShopItemCategory; label: string }[] = [{ value: 'ALL', label: 'Tous les produits' }];

  get filteredItems(): ShopItem[] {
    const term = this.search.trim().toLowerCase();
    return this.items.filter((item) => item.active && item.stock > 0
      && (this.selectedCategory === 'ALL' || item.category === this.selectedCategory)
      && (!term || item.name.toLowerCase().includes(term) || item.code.toLowerCase().includes(term)));
  }
  get cartLines(): CartLine[] { return [...this.cart.values()]; }
  get itemCount(): number { return this.cartLines.reduce((sum, line) => sum + line.quantity, 0); }
  get total(): number { return this.cartLines.reduce((sum, line) => sum + line.quantity * line.item.sellingPrice, 0); }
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

  ngOnInit(): void {
    this.activeTab = this.route.snapshot.data['initialTab'] === 'FUEL' ? 'FUEL' : 'SHOP';
    this.load();
  }
  ngOnDestroy(): void { clearTimeout(this.confirmationTimer); this.requests.unsubscribe(); }
  switchTab(tab: 'SHOP' | 'FUEL' | 'HISTORY'): void {
    if (this.isSubmitting) return;
    this.activeTab = tab;
    if (tab !== 'HISTORY') this.selectedHistorySale = null;
    if (tab !== 'FUEL' && this.selectedFuel) {
      this.selectedFuel = null;
      this.chooseMethod('CASH');
    }
    this.errorMessage = '';
  }
  selectFuel(transaction: FuelTransaction): void {
    if (this.isSubmitting) return;
    clearTimeout(this.confirmationTimer);
    this.completedSale = null;
    this.fuelSuccess = '';
    this.errorMessage = '';
    this.selectedFuel = transaction;
    this.selectedHistorySale = null;
    this.chooseMethod('CASH');
  }
  addMatchingCode(): void {
    const code = this.search.trim().toLowerCase();
    if (!code) return;
    const item = this.items.find(candidate => candidate.active && candidate.stock > 0 && candidate.code.toLowerCase() === code);
    if (item) {
      this.add(item);
      this.search = '';
    }
  }
  dismissSelection(): void {
    if (this.isSubmitting) return;
    this.selectedFuel = null;
    this.chooseMethod('CASH');
  }
  startNewSale(): void {
    clearTimeout(this.confirmationTimer);
    this.completedSale = null;
    this.fuelSuccess = '';
    this.errorMessage = '';
    this.productSearch?.nativeElement.focus();
  }
  load(): void {
    if (this.stationId === null || this.isSubmitting) return;
    this.isLoading = true; this.errorMessage = '';
    this.isCheckingSession = true;
    this.sessionError = '';
    this.catalogError = '';
    this.requests.add(this.shopService.findCategories(this.stationId).subscribe({
      next: categories => this.categories = [{ value: 'ALL', label: 'Tous les produits' }, ...categories.map(category => ({value: category.code, label: category.name}))],
      error: () => this.catalogError = 'Impossible de charger les catégories.'
    }));
    this.requests.add(this.registerService.findCurrent().pipe(finalize(() => this.isCheckingSession = false)).subscribe({
      next: (session) => this.session = session,
      error: (error: HttpErrorResponse) => {
        this.session = null;
        if (error.status !== 409) this.sessionError = 'Impossible de vérifier la session de caisse.';
      }
    }));
    this.requests.add(this.shopService.findItems(this.stationId).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (page) => {
        this.items = page.content;
        for (const line of this.cartLines) {
          const updated = this.items.find(item => item.id === line.item.id);
          if (updated) this.cart.set(updated.id, { ...line, item: updated });
        }
      },
      error: () => this.catalogError = 'Impossible de charger le catalogue.'
    }));
    this.loadFuel();
  }
  loadFuel(page = 0): void {
    if (this.stationId === null || this.isLoadingFuel) return;
    this.isLoadingFuel = true;
    this.fuelError = '';
    this.requests.add(this.fuelService.findAwaitingPaymentByStation(this.stationId, page)
      .pipe(finalize(() => this.isLoadingFuel = false)).subscribe({
        next: (result) => {
          this.fuelPage = result.number;
          this.fuelTotalPages = result.totalPages;
          this.fuelTotalElements = result.totalElements;
          this.transactions = result.content.filter(transaction => transaction.transactionStatus === 'DISPENSED'
            && transaction.saleStatus !== 'PAID' && transaction.saleStatus !== 'UNPAID');
          if (this.selectedFuel) this.selectedFuel = this.transactions.find(transaction => transaction.id === this.selectedFuel?.id) ?? null;
        },
        error: () => this.fuelError = 'Impossible de charger les distributions.'
      }));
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
    if (this.isSubmitting || !item.active || item.stock <= 0) return;
    if (this.selectedFuel) { this.selectedFuel = null; this.chooseMethod('CASH'); }
    this.selectedHistorySale = null;
    this.activeTab = 'SHOP';
    clearTimeout(this.confirmationTimer);
    this.completedSale = null;
    this.errorMessage = '';
    const line = this.cart.get(item.id);
    if (line && line.quantity >= item.stock) { this.errorMessage = `Stock maximal atteint pour ${item.name}.`; return; }
    const updatedCart = new Map(this.cart);
    updatedCart.set(item.id, { item, quantity: (line?.quantity ?? 0) + 1 });
    this.cart = updatedCart;
  }
  addFromCatalog(event: Event, item: ShopItem): void {
    event.preventDefault();
    event.stopPropagation();
    this.add(item);
  }
  selectHistorySale(sale: ShopSale): void {
    this.selectedHistorySale = sale;
    this.selectedFuel = null;
  }
  decrement(itemId: number): void {
    if (this.isSubmitting) return;
    const line = this.cart.get(itemId); if (!line) return;
    const updatedCart = new Map(this.cart);
    if (line.quantity <= 1) updatedCart.delete(itemId); else updatedCart.set(itemId, { ...line, quantity: line.quantity - 1 });
    this.cart = updatedCart;
  }
  remove(itemId: number): void {
    if (this.isSubmitting) return;
    const updatedCart = new Map(this.cart);
    updatedCart.delete(itemId);
    this.cart = updatedCart;
  }
  clearCart(): void { if (this.isSubmitting) return; this.cart = new Map(); this.startNewSale(); }
  chooseMethod(method: PaymentMethod): void { if (!this.isSubmitting) this.paymentForm.reset({ paymentMethod: method, receivedAmount: null, externalReference: '' }); }
  checkout(): void {
    if (this.selectedFuel) { this.checkoutFuel(); return; }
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
        this.cart = new Map();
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
  checkoutFuel(): void {
    if (this.isSubmitting || !this.session || !this.selectedFuel || this.remainingFuelAmount <= 0) return;
    const payment = this.paymentForm.getRawValue();
    if (payment.paymentMethod === 'CASH' && (payment.receivedAmount ?? 0) < this.remainingFuelAmount) {
      this.errorMessage = 'Le montant reçu est insuffisant.'; return;
    }
    if (payment.paymentMethod !== 'CASH' && !payment.externalReference.trim()) {
      this.errorMessage = 'La référence du paiement est obligatoire.'; return;
    }
    const transaction = this.selectedFuel;
    this.isSubmitting = true;
    this.errorMessage = '';
    this.fuelService.pay(transaction.id, {
      paymentMethod: payment.paymentMethod, amount: this.remainingFuelAmount, status: 'COMPLETED',
      cashReceived: payment.paymentMethod === 'CASH' ? payment.receivedAmount : null,
      externalReference: payment.paymentMethod === 'CASH' ? null : payment.externalReference.trim(),
      failureReason: null, operationKey: crypto.randomUUID()
    }).pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: (sale) => {
        this.transactions = this.transactions.filter(item => item.id !== transaction.id);
        this.fuelTotalElements = Math.max(0, this.fuelTotalElements - 1);
        this.selectedFuel = null;
        this.chooseMethodAfterPayment();
        this.fuelSuccess = `Distribution n° ${transaction.id} encaissée · Monnaie rendue : ${sale.changeAmount.toFixed(2)} DH`;
        clearTimeout(this.confirmationTimer);
        this.confirmationTimer = setTimeout(() => this.fuelSuccess = '', 6000);
      },
      error: (error: HttpErrorResponse) => this.setError(error)
    });
  }
  private chooseMethodAfterPayment(): void {
    this.paymentForm.reset({ paymentMethod: 'CASH', receivedAmount: null, externalReference: '' });
  }
  private setError(error: HttpErrorResponse): void { this.errorMessage = (error.error as ApiError | null)?.message || 'L’opération a échoué.'; }
}
