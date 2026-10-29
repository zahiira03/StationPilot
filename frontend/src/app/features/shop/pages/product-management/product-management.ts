import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideAlertTriangle, LucideImagePlus, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideTrash2, LucideX } from '@lucide/angular';
import { EMPTY, expand, finalize, Observable, reduce, switchMap } from 'rxjs';

import { TokenStorageService } from '../../../../core/auth/token-storage';
import { ShopCategory, ShopItem, ShopItemCategory } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';

import { DashboardService } from '../../../dashboard/services/dashboard.service';
import { TopProduct } from '../../../dashboard/models/dashboard.model';
interface ApiError { message?: string; }

@Component({
  selector: 'app-product-management',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, LucideAlertTriangle, LucideImagePlus, LucidePackagePlus, LucidePencil, LucidePlus, LucideRefreshCw, LucideSearch, LucideSlidersHorizontal, LucideTrash2, LucideX],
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
    category: new FormControl<ShopItemCategory>('', { nonNullable: true, validators: [Validators.required] }),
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
  statusFilter = 'ALL';
  page = 1;
  readonly pageSize = 8;
  private readonly dashboardService = inject(DashboardService);
  topProducts: TopProduct[] = [];
  salesToday: number | null = null;
  salesError = '';
  get activeCount(): number { return this.items.filter(item => item.active).length; }
  get lowCount(): number { return this.items.filter(item => item.active && item.stock > 0 && item.lowStock).length; }
  get emptyCount(): number { return this.items.filter(item => item.active && item.stock <= 0).length; }
  get stockAlerts(): ShopItem[] { return this.items.filter(item => item.active && (item.stock <= 0 || item.lowStock)).sort((a,b) => a.stock - b.stock); }
  get pageCount(): number { return Math.max(1, Math.ceil(this.filteredItems.length / this.pageSize)); }
  get currentPage(): number { return Math.min(this.page, this.pageCount); }
  get visibleItems(): ShopItem[] { return this.filteredItems.slice((this.currentPage - 1) * this.pageSize, this.currentPage * this.pageSize); }
  get firstResult(): number { return this.filteredItems.length ? (this.currentPage - 1) * this.pageSize + 1 : 0; }
  get lastResult(): number { return Math.min(this.currentPage * this.pageSize, this.filteredItems.length); }
  get pages(): number[] {
    const start = Math.max(1, Math.min(this.currentPage - 2, this.pageCount - 4));
    return Array.from({length: Math.min(5, this.pageCount)}, (_, index) => start + index);
  }
  stockStatus(item: ShopItem): string { return !item.active ? 'Inactif' : item.stock <= 0 ? 'Rupture' : item.lowStock ? 'Stock faible' : 'Disponible'; }
  readonly chartColors = ['#0879ff','#9b5cff','#ffb44a','#04c9a0','#45b6d8','#8f9bb6'];
  get categoryChart(): string {
    let cursor = 0;
    const segments = this.categories.map((category, index) => {
      const start = cursor;
      cursor += this.items.length ? this.categoryCount(category.value) / this.items.length * 100 : 0;
      return this.chartColors[index % this.chartColors.length] + ' ' + start + '% ' + cursor + '%';
    });
    return this.items.length ? 'conic-gradient(' + segments.join(',') + ')' : '#edf2fa';
  }
  exportReport(): void {
    const quote = (value: unknown) => '"' + String(value ?? '').replace(/"/g, '""').replace(/^[=+@-]/, "'$&") + '"';
    const rows = [['Code','Produit','Catégorie','Prix (DH)','Stock','Seuil','Statut'], ...this.filteredItems.map(item => [item.code,item.name,this.categoryLabel(item.category),item.sellingPrice,item.stock,item.minimumStock,this.stockStatus(item)])];
    const url = URL.createObjectURL(new Blob(['\uFEFF' + rows.map(row => row.map(quote).join(';')).join('\r\n')], {type:'text/csv;charset=utf-8;'}));
    const link = document.createElement('a'); link.href = url; link.download = 'boutique-stock.csv'; link.click(); URL.revokeObjectURL(url);
  }
  private loadSales(): void {
    if (!this.stationId || !this.tokenStorage.getCurrentUser()?.roles.includes('ADMIN')) return;
    const now = new Date();
    const date = (d: Date) => d.getFullYear() + '-' + String(d.getMonth()+1).padStart(2,'0') + '-' + String(d.getDate()).padStart(2,'0');
    const from = date(now), to = date(new Date(now.getFullYear(),now.getMonth(),now.getDate()+1));
    this.dashboardService.getTopProducts(this.stationId,from,to).subscribe({next: products => this.topProducts = products,error: () => this.salesError = 'Ventes indisponibles.'});
    this.dashboardService.getFuelKpis(this.stationId,from,to).subscribe({next: kpis => this.salesToday = kpis.hourlySales.reduce((sum,point) => sum + point.shopAmountMad,0),error: () => this.salesError = 'Ventes indisponibles.'});
  }
  editingItem: ShopItem | null = null;
  stockItem: ShopItem | null = null;
  panel: 'ITEM' | 'STOCK' | null = null;
  isLoading = true;
  isSubmitting = false;
  selectedImageFile: File | null = null;
  imagePreviewUrl: string | null = null;
  errorMessage = '';
  selectedCategory: ShopItemCategory | 'ALL' = 'ALL';
  categoryRecords: ShopCategory[] = [];
  categoriesLoading = false;
  categoryError = '';
  categorySaving = false;
  showCategoryManager = false;
  editingCategoryId: number | null = null;
  readonly categoryName = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] });
  get categories(): { value: string; label: string }[] {
    return this.categoryRecords.map(category => ({ value: category.code, label: category.name }));
  }
  categoryColor(code: string): string {
    const index = Math.max(0, this.categoryRecords.findIndex(category => category.code === code));
    return this.chartColors[index % this.chartColors.length];
  }
  loadCategories(): void {
    if (!this.stationId) return;
    this.categoriesLoading = true;
    this.categoryError = '';
    this.shopService.findCategories(this.stationId).pipe(finalize(() => this.categoriesLoading = false)).subscribe({
      next: categories => this.categoryRecords = categories,
      error: () => this.categoryError = 'Impossible de charger les catégories.'
    });
  }
  editCategory(category: ShopCategory): void {
    this.editingCategoryId = category.id;
    this.categoryName.setValue(category.name);
  }
  cancelCategoryEdit(): void { this.editingCategoryId = null; this.categoryName.reset(); }
  saveCategory(): void {
    const name = this.categoryName.value.trim();
    if (this.categoryName.invalid || !name || !this.stationId || this.categorySaving) { this.categoryName.markAsTouched(); return; }
    this.categorySaving = true; this.categoryError = '';
    const editing = this.editingCategoryId !== null;
    const request = editing ? this.shopService.renameCategory(this.editingCategoryId!, name) : this.shopService.createCategory(this.stationId, name);
    request.pipe(finalize(() => this.categorySaving = false)).subscribe({
      next: category => {
        this.categoryRecords = [...this.categoryRecords.filter(item => item.id !== category.id), category].sort((a,b) => a.name.localeCompare(b.name, 'fr'));
        if (!editing) this.itemForm.controls.category.setValue(category.code);
        this.cancelCategoryEdit();
      },
      error: (error: HttpErrorResponse) => this.categoryError = error.status === 409 ? 'Cette catégorie existe déjà.' : error.error?.message || 'Impossible d’enregistrer la catégorie.'
    });
  }

  get filteredItems(): ShopItem[] {
    const term = this.search.trim().toLowerCase();
    return this.items.filter((item) =>
      (this.selectedCategory === 'ALL' || item.category === this.selectedCategory) && (this.statusFilter === 'ALL' || this.stockStatus(item) === this.statusFilter)
      && (!term || item.name.toLowerCase().includes(term) || item.code.toLowerCase().includes(term))
    );
  }
  categoryCount(category: ShopItemCategory | 'ALL'): number {
    return category === 'ALL' ? this.items.length : this.items.filter((item) => item.category === category).length;
  }
  categoryLabel(category: ShopItemCategory): string {
    return this.categories.find((item) => item.value === category)?.label ?? 'Catégorie indisponible';
  }

  ngOnInit(): void { this.load(); this.loadSales(); this.loadCategories(); }
  load(): void {
    if (this.stationId === null) { this.isLoading = false; return; }
    this.isLoading = true;
    this.shopService.findItems(this.stationId).pipe(
      expand(result => result.number + 1 < result.totalPages ? this.shopService.findItems(this.stationId!, result.number + 1) : EMPTY),
      reduce((items: ShopItem[], result) => [...items, ...result.content], []),
      finalize(() => this.isLoading = false)).subscribe({
      next: items => { this.items = items; this.errorMessage = ''; },
      error: () => this.errorMessage = 'Impossible de charger les produits.'
    });
  }
  openCreate(): void {
    this.editingItem = null; this.panel = 'ITEM';
    this.itemForm.reset({ code: '', name: '', category: this.categories[0]?.value ?? '', sellingPrice: null, initialStock: 0, minimumStock: 0, active: true });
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
