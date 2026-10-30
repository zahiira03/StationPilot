import { passwordPolicy } from '../../../../core/auth/password-policy';
import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideUsers, LucideClock3, LucidePlus, LucideSearch } from '@lucide/angular';
import { finalize } from 'rxjs';

import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';
import { AppUser, AppUserRequest, UserRole, UserStatus } from '../../models/user.model';
import { UserService } from '../../services/user.service';

@Component({ selector: 'app-user-management', imports: [ReactiveFormsModule, LucideUsers, LucideClock3, LucidePlus, LucideSearch], templateUrl: './user-management.html', styleUrl: './user-management.scss' })
export class UserManagement implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly userService = inject(UserService);
  readonly roles: UserRole[] = ['ADMIN', 'OPERATOR', 'CASHIER'];
  stations: Station[] = [];
  users: AppUser[] = [];
  stationId: number | null = null;
  isLoading = true;
  isSaving = false;
  showCreateForm = false;
  search = '';
  roleFilter = '';
  statusFilter = '';
  page = 1;
  readonly pageSize = 8;
  private loadRequest = 0;
  get activeCount(): number { return this.users.filter(user => user.userStatus === 'ACTIVE').length; }
  get filteredUsers(): AppUser[] {
    const normalize = (value: string) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
    const query = normalize(this.search.trim());
    return this.users.filter(user =>
      (!this.roleFilter || user.role === this.roleFilter) &&
      (!this.statusFilter || user.userStatus === this.statusFilter) &&
      normalize([user.firstName, user.lastName, user.username, user.phone, user.email].join(' ')).includes(query));
  }
  get pageCount(): number { return Math.max(1, Math.ceil(this.filteredUsers.length / this.pageSize)); }
  get currentPage(): number { return Math.min(this.page, this.pageCount); }
  get visibleUsers(): AppUser[] { return this.filteredUsers.slice((this.currentPage - 1) * this.pageSize, this.currentPage * this.pageSize); }
  get firstResult(): number { return this.filteredUsers.length ? (this.currentPage - 1) * this.pageSize + 1 : 0; }
  get lastResult(): number { return Math.min(this.currentPage * this.pageSize, this.filteredUsers.length); }
  get pages(): number[] {
    const start = Math.max(1, Math.min(this.currentPage - 2, this.pageCount - 4));
    return Array.from({ length: Math.min(5, this.pageCount) }, (_, index) => start + index);
  }
  setFilter(field: 'search' | 'roleFilter' | 'statusFilter', value: string): void { this[field] = value; this.page = 1; }
  initials(user: AppUser): string { return (user.firstName.charAt(0) + user.lastName.charAt(0)).toUpperCase(); }
  errorMessage = '';

  readonly form = new FormGroup({
    firstName: new FormControl('', { nonNullable: true, validators: Validators.required }),
    lastName: new FormControl('', { nonNullable: true, validators: Validators.required }),
    username: new FormControl('', { nonNullable: true, validators: Validators.required }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.minLength(8), passwordPolicy] }),
    email: new FormControl('', { nonNullable: true, validators: Validators.email }),
    phone: new FormControl('', { nonNullable: true }),
    role: new FormControl<UserRole>('OPERATOR', { nonNullable: true, validators: Validators.required }),
    street: new FormControl('', { nonNullable: true }), city: new FormControl('', { nonNullable: true }), country: new FormControl('', { nonNullable: true })
  });

  ngOnInit(): void {
    this.stationService.findAll().subscribe({
      next: stations => { this.stations = stations; if (stations.length > 0) this.selectStation(stations[0].id); else this.isLoading = false; },
      error: () => { this.errorMessage = 'Impossible de charger les stations.'; this.isLoading = false; }
    });
  }
  onStationChange(event: Event): void { this.selectStation(Number((event.target as HTMLSelectElement).value)); }
  selectStation(id: number): void { this.stationId = id; this.page = 1; this.users = []; this.loadUsers(); }
  loadUsers(): void {
    if (this.stationId === null) return;
    this.isLoading = true; this.errorMessage = '';
    const request = ++this.loadRequest;
    this.userService.findAllByStation(this.stationId).pipe(finalize(() => { if (request === this.loadRequest) this.isLoading = false; })).subscribe({
      next: users => { if (request === this.loadRequest) this.users = users; },
      error: () => { if (request === this.loadRequest) this.errorMessage = 'Impossible de charger les employés.'; }
    });
  }
  save(): void {
    if (this.form.invalid || this.stationId === null) { this.form.markAllAsTouched(); return; }
    const v = this.form.getRawValue();
    const request: AppUserRequest = { firstName: v.firstName.trim(), lastName: v.lastName.trim(), username: v.username.trim(), password: v.password, email: v.email.trim() || null, phone: v.phone.trim() || null, role: v.role, stationId: this.stationId, address: { street: v.street.trim(), city: v.city.trim(), country: v.country.trim() } };
    this.isSaving = true; this.errorMessage = '';
    this.userService.create(request).pipe(finalize(() => this.isSaving = false)).subscribe({ next: () => { this.form.reset({ role: 'OPERATOR' }); this.showCreateForm = false; this.loadUsers(); }, error: () => this.errorMessage = 'Impossible de créer cet utilisateur. Vérifiez les informations et l’unicité du nom d’utilisateur.' });
  }
  roleLabel(role: UserRole): string { return ({ ADMIN: 'Administrateur', OPERATOR: 'Opérateur', CASHIER: 'Caissier' })[role]; }
  toggleStatus(user: AppUser): void {
    const status: UserStatus = user.userStatus === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.userService.changeStatus(user.id, status).subscribe({ next: () => this.loadUsers(), error: () => this.errorMessage = 'Impossible de modifier le statut de cet utilisateur.' });
  }
  remove(user: AppUser): void {
    if (!confirm(`Supprimer l’utilisateur « ${user.firstName} ${user.lastName} » ?`)) return;
    this.userService.delete(user.id).subscribe({ next: () => this.loadUsers(), error: () => this.errorMessage = 'Cet utilisateur ne peut pas être supprimé.' });
  }
}
