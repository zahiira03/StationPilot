import { Component, inject, OnInit } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';

import { Station } from '../../../stations/models/station.model';
import { StationService } from '../../../stations/services/station.service';
import { AppUser, AppUserRequest, UserRole, UserStatus } from '../../models/user.model';
import { UserService } from '../../services/user.service';

@Component({ selector: 'app-user-management', imports: [ReactiveFormsModule], templateUrl: './user-management.html', styleUrl: './user-management.scss' })
export class UserManagement implements OnInit {
  private readonly stationService = inject(StationService);
  private readonly userService = inject(UserService);
  readonly roles: UserRole[] = ['ADMIN', 'OPERATOR', 'CASHIER'];
  stations: Station[] = [];
  users: AppUser[] = [];
  stationId: number | null = null;
  isLoading = true;
  isSaving = false;
  errorMessage = '';

  readonly form = new FormGroup({
    firstName: new FormControl('', { nonNullable: true, validators: Validators.required }),
    lastName: new FormControl('', { nonNullable: true, validators: Validators.required }),
    username: new FormControl('', { nonNullable: true, validators: Validators.required }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.minLength(8)] }),
    email: new FormControl('', { nonNullable: true, validators: Validators.email }),
    phone: new FormControl('', { nonNullable: true }),
    role: new FormControl<UserRole>('OPERATOR', { nonNullable: true, validators: Validators.required }),
    street: new FormControl('', { nonNullable: true }), city: new FormControl('', { nonNullable: true }), country: new FormControl('', { nonNullable: true })
  });

  ngOnInit(): void {
    this.stationService.findAll().pipe(finalize(() => this.isLoading = false)).subscribe({
      next: stations => { this.stations = stations; if (stations.length > 0) this.selectStation(stations[0].id); },
      error: () => this.errorMessage = 'Impossible de charger les stations.'
    });
  }
  onStationChange(event: Event): void { this.selectStation(Number((event.target as HTMLSelectElement).value)); }
  selectStation(id: number): void { this.stationId = id; this.loadUsers(); }
  loadUsers(): void {
    if (this.stationId === null) return;
    this.isLoading = true; this.errorMessage = '';
    this.userService.findAllByStation(this.stationId).pipe(finalize(() => this.isLoading = false)).subscribe({ next: users => this.users = users, error: () => this.errorMessage = 'Impossible de charger les utilisateurs.' });
  }
  save(): void {
    if (this.form.invalid || this.stationId === null) { this.form.markAllAsTouched(); return; }
    const v = this.form.getRawValue();
    const request: AppUserRequest = { firstName: v.firstName.trim(), lastName: v.lastName.trim(), username: v.username.trim(), password: v.password, email: v.email.trim() || null, phone: v.phone.trim() || null, role: v.role, stationId: this.stationId, address: { street: v.street.trim(), city: v.city.trim(), country: v.country.trim() } };
    this.isSaving = true; this.errorMessage = '';
    this.userService.create(request).pipe(finalize(() => this.isSaving = false)).subscribe({ next: () => { this.form.reset({ role: 'OPERATOR' }); this.loadUsers(); }, error: () => this.errorMessage = 'Impossible de créer cet utilisateur. Vérifiez les informations et l’unicité du nom d’utilisateur.' });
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
