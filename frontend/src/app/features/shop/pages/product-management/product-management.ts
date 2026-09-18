import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideAlertTriangle, LucideImagePlus, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideTrash2, LucideX } from '@lucide/angular';
import { finalize, Observable, switchMap } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { ShopItem, ShopItemCategory } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';

interface ApiError { message?: string; }

@Component({
  selector: 'app-product-management',
  imports: [DecimalPipe, ReactiveFormsModule, LucideAlertTriangle, LucideImagePlus, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideTrash2, LucideX],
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
  readonly imageAltText = new FormControl('', { nonNullable: true, validators: [Validators.maxLength(255)] });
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
  selectedImageFile: File | null = null;
  imagePreviewUrl: string | null = null;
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
    this.resetImageSelection();
    this.imageAltText.setValue('');
  }
  openEdit(item: ShopItem): void {
    this.editingItem = item; this.panel = 'ITEM';
    this.itemForm.reset({ code: item.code, name: item.name, category: item.category, sellingPrice: item.sellingPrice, initialStock: item.stock, minimumStock: item.minimumStock, active: item.active });
    this.resetImageSelection(item.imageSecureUrl);
    this.imageAltText.setValue(item.imageAltText ?? `Photo du produit ${item.name}`);
  }
  openStock(item: ShopItem): void {
    this.stockItem = item; this.panel = 'STOCK';
    this.stockForm.reset({ movementType: 'PURCHASE', quantityChange: null, reason: '', reference: '' });
  }
  closePanel(): void {
    this.panel = null; this.editingItem = null; this.stockItem = null; this.errorMessage = '';
    this.resetImageSelection();
  }
  selectImage(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.errorMessage = 'Choisissez une image JPEG, PNG ou WebP.'; input.value = ''; return;
    }
    if (file.size > 2 * 1024 * 1024) {
      this.errorMessage = 'L’image ne doit pas dépasser 2 Mo.'; input.value = ''; return;
    }
    this.releaseObjectPreview();
    this.selectedImageFile = file;
    this.imagePreviewUrl = URL.createObjectURL(file);
    this.errorMessage = '';
  }
  deleteImage(): void {
    if (!this.editingItem?.imagePublicId || this.isSubmitting) return;
    if (!confirm('Supprimer définitivement la photo de ce produit ?')) return;
    this.execute(this.shopService.deleteItemImage(this.editingItem.id));
  }
  saveItem(): void {
    if (this.itemForm.invalid || this.imageAltText.invalid || this.stationId === null) {
      this.itemForm.markAllAsTouched(); this.imageAltText.markAsTouched(); return;
    }
    const value = this.itemForm.getRawValue();
    let request: Observable<ShopItem> = this.editingItem
      ? this.shopService.updateItem(this.editingItem.id, { code: value.code, name: value.name, category: value.category, sellingPrice: value.sellingPrice!, minimumStock: value.minimumStock, active: value.active })
      : this.shopService.createItem({ code: value.code, name: value.name, category: value.category, sellingPrice: value.sellingPrice!, initialStock: value.initialStock, minimumStock: value.minimumStock, stationId: this.stationId });
    if (this.selectedImageFile) {
      const file = this.selectedImageFile;
      const altText = this.imageAltText.value;
      request = request.pipe(switchMap((item) => this.shopService.uploadItemImage(item.id, file, altText)));
    }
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
  private execute(request: Observable<ShopItem>): void {
    this.isSubmitting = true; this.errorMessage = '';
    request.pipe(finalize(() => this.isSubmitting = false)).subscribe({
      next: () => { this.closePanel(); this.load(); },
      error: (error: HttpErrorResponse) => this.errorMessage = (error.error as ApiError | null)?.message || 'L’opération a échoué.'
    });
  }
  private resetImageSelection(existingUrl: string | null = null): void {
    this.releaseObjectPreview();
    this.selectedImageFile = null;
    this.imagePreviewUrl = existingUrl;
  }
  private releaseObjectPreview(): void {
    if (this.imagePreviewUrl?.startsWith('blob:')) URL.revokeObjectURL(this.imagePreviewUrl);
  }
}
