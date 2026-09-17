import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideAlertTriangle, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideX } from '@lucide/angular';
import { finalize } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { ShopItem, ShopItemCategory } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';

interface ApiError { message?: string; }

@Component({
  selector: 'app-product-management',
  imports: [DecimalPipe, ReactiveFormsModule, LucideAlertTriangle, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideX],
  templateUrl: './product-management.html',
  styleUrl: './product-management.scss'
})
export class ProductManagement implements OnInit {
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly shopService = inject(ShopService);
  readonly stationId = this.tokenStorage.getCurrentUser()?.stationId ?? null;
  readonly itemForm = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(50)] }),
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    category: new FormControl<ShopItemCategory>('OTHER', { nonNullable: true, validators: [Validators.required] }),
    sellingPrice: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
    initialStock: new FormControl(0, { nonNullable: true, validators: [Validators.min(0)] }),
    minimumStock: new FormControl(0, { nonNullable: true, validators: [Validators.min(0)] }),
    active: new FormControl(true, { nonNullable: true })
  });
  readonly stockForm = new FormGroup({
    movementType: new FormControl<'PURCHASE' | 'MANUAL_ADJUSTMENT' | 'LOSS' | 'DAMAGE'>('PURCHASE', { nonNullable: true }),
    quantityChange: new FormControl<number | null>(null, [Validators.required]),
    reason: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] }),
    reference: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(100)] })
  });
  items: ShopItem[] = [];
  search = '';
  editingItem: ShopItem | null = null;
  stockItem: ShopItem | null = null;
  panel: 'ITEM' | 'STOCK' | null = null;
  isLoading = true;
  isSubmitting = false;
  errorMessage = '';
  selectedCategory: ShopItemCategory | 'ALL' = 'ALL';
  readonly categories: { value: ShopItemCategory; label: string }[] = [
    { value: 'BEVERAGES', label: 'Boissons' }, { value: 'SNACKS', label: 'Snacks' },
    { value: 'CAR_CARE', label: 'Entretien automobile' }, { value: 'OILS_AND_FLUIDS', label: 'Huiles et fluides' },
    { value: 'ACCESSORIES', label: 'Accessoires' }, { value: 'OTHER', label: 'Autres' }
  ];

  get filteredItems(): ShopItem[] {
    const term = this.search.trim().toLowerCase();
    return this.items.filter((item) =>
      (this.selectedCategory === 'ALL' || item.category === this.selectedCategory)
      && (!term || item.name.toLowerCase().includes(term) || item.code.toLowerCase().includes(term))
    );
  }
  categoryCount(category: ShopItemCategory | 'ALL'): number {
    return category === 'ALL' ? this.items.length : this.items.filter((item) => item.category === category).length;
  }
  categoryLabel(category: ShopItemCategory): string {
    return this.categories.find((item) => item.value === category)?.label ?? 'Autres';
  }

  ngOnInit(): void { this.load(); }
  load(): void {
    if (this.stationId === null) return;
    this.isLoading = true;
    this.shopService.findItems(this.stationId).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: (page) => this.items = page.content,
      error: () => this.errorMessage = 'Impossible de charger les produits.'
    });
  }
  openCreate(): void {
    this.editingItem = null; this.panel = 'ITEM';
    this.itemForm.reset({ code: '', name: '', category: 'OTHER', sellingPrice: null, initialStock: 0, minimumStock: 0, active: true });
  }
  openEdit(item: ShopItem): void {
    this.editingItem = item; this.panel = 'ITEM';
    this.itemForm.reset({ code: item.code, name: item.name, category: item.category, sellingPrice: item.sellingPrice, initialStock: item.stock, minimumStock: item.minimumStock, active: item.active });
  }
  openStock(item: ShopItem): void {
    this.stockItem = item; this.panel = 'STOCK';
    this.stockForm.reset({ movementType: 'PURCHASE', quantityChange: null, reason: '', reference: '' });
  }
  closePanel(): void { this.panel = null; this.editingItem = null; this.stockItem = null; this.errorMessage = ''; }
  saveItem(): void {
    if (this.itemForm.invalid || this.stationId === null) { this.itemForm.markAllAsTouched(); return; }
    const value = this.itemForm.getRawValue();
    const request = this.editingItem
      ? this.shopService.updateItem(this.editingItem.id, { code: value.code, name: value.name, category: value.category, sellingPrice: value.sellingPrice!, minimumStock: value.minimumStock, active: value.active })
      : this.shopService.createItem({ code: value.code, name: value.name, category: value.category, sellingPrice: value.sellingPrice!, initialStock: value.initialStock, minimumStock: value.minimumStock, stationId: this.stationId });
    this.execute(request);
  }
  saveStock(): void {
    if (this.stockForm.invalid || !this.stockItem) { this.stockForm.markAllAsTouched(); return; }
    const value = this.stockForm.getRawValue();
    const signedQuantity = ['LOSS', 'DAMAGE'].includes(value.movementType)
      ? -Math.abs(value.quantityChange!) : value.quantityChange!;
    this.execute(this.shopService.adjustStock(this.stockItem.id, {
      movementType: value.movementType, quantityChange: signedQuantity,
      reason: value.reason.trim(), reference: value.reference.trim() || null
    }));
  }
  private execute(request: import('rxjs').Observable<ShopItem>): void {
    this.isSubmitting = true; this.errorMessage = '';
    request.pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: () => { this.closePanel(); this.load(); },
      error: (error: HttpErrorResponse) => this.errorMessage = (error.error as ApiError | null)?.message || 'L’opération a échoué.'
    });
  }
}
