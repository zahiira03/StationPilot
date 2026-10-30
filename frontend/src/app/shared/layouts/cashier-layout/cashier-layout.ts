import { Component, ElementRef, HostListener, inject, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { LucideBell, LucideChevronDown, LucideCircleHelp, LucideInfo, LucideLogOut, LucideMonitorCog, LucideShieldCheck, LucideUserRound, LucideX } from '@lucide/angular';
import { finalize, Subscription } from 'rxjs';

import { AuthService } from '../../../features/auth/services/auth';
import { TokenStorageService } from '../../../core/auth/token-storage';
import { CashRegisterSession } from '../../../features/fuel-transactions/models/fuel-transaction.model';
import { CashRegisterSessionService } from '../../../features/fuel-transactions/services/cash-register-session.service';
import { AppUser } from '../../../features/users/models/user.model';
import { UserService } from '../../../features/users/services/user.service';

interface ProfileApiError { message?: string; }

@Component({
  selector: 'app-cashier-layout',
  imports: [RouterLink, RouterOutlet, ReactiveFormsModule, LucideBell, LucideChevronDown, LucideCircleHelp, LucideInfo, LucideLogOut, LucideMonitorCog, LucideShieldCheck, LucideUserRound, LucideX],
  templateUrl: './cashier-layout.html',
  styleUrl: './cashier-layout.scss'
})
export class CashierLayout implements OnInit, OnDestroy {
  @ViewChild('profileTrigger') private profileTrigger?: ElementRef<HTMLButtonElement>;
  private readonly host: ElementRef<HTMLElement> = inject(ElementRef);
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly auth = inject(AuthService);
  private readonly registerService = inject(CashRegisterSessionService);
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);
  private readonly subscriptions = new Subscription();

  readonly user = this.tokenStorage.getCurrentUser();
  session: CashRegisterSession | null = null;
  menuOpen = false;
  profileOpen = false;
  profile: AppUser | null = null;
  profileLoading = false;
  profileSaving = false;
  profileError = '';
  profileSuccess = '';
  readonly profileForm = new FormGroup({
    phone: new FormControl('', [Validators.pattern(/^\+?[0-9]{8,15}$/)]),
    street: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    city: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    country: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] })
  });

  get initials(): string {
    return (this.user?.username ?? 'CA').slice(0, 2).toUpperCase();
  }

  ngOnInit(): void {
    this.subscriptions.add(this.registerService.currentSession$.subscribe(session => this.session = session));
    this.subscriptions.add(this.registerService.findCurrent().subscribe({ error: () => this.session = null }));
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  toggleMenu(): void {
    this.menuOpen = !this.menuOpen;
    if (this.menuOpen) setTimeout(() => this.host.nativeElement.querySelector<HTMLElement>('[role="menuitem"]')?.focus());
  }

  closeMenu(restoreFocus = false): void {
    this.menuOpen = false;
    if (restoreFocus) this.profileTrigger?.nativeElement.focus();
  }

  showProfile(): void {
    this.closeMenu();
    this.profileOpen = true;
    this.profileError = '';
    this.profileSuccess = '';
    this.loadProfile();
  }

  loadProfile(): void {
    if (this.profileLoading) return;
    this.profileLoading = true;
    this.subscriptions.add(this.userService.findOwnProfile().pipe(finalize(() => this.profileLoading = false)).subscribe({
      next: profile => {
        this.profile = profile;
        this.profileForm.reset({
          phone: profile.phone ?? '',
          street: profile.address?.street ?? '',
          city: profile.address?.city ?? '',
          country: profile.address?.country ?? ''
        });
      },
      error: (error: HttpErrorResponse) => {
        const apiMessage = (error.error as ProfileApiError | null)?.message;
        this.profileError = apiMessage
          ? `Impossible de charger vos informations : ${apiMessage}`
          : `Impossible de charger vos informations (HTTP ${error.status || 'indisponible'}).`;
      }
    }));
  }

  saveProfile(): void {
    if (this.profileForm.invalid || this.profileSaving) {
      this.profileForm.markAllAsTouched();
      return;
    }
    const value = this.profileForm.getRawValue();
    this.profileSaving = true;
    this.profileError = '';
    this.profileSuccess = '';
    this.subscriptions.add(this.userService.updateOwnProfile({
      phone: value.phone?.trim() || null,
      address: { street: value.street.trim(), city: value.city.trim(), country: value.country.trim() }
    }).pipe(finalize(() => this.profileSaving = false)).subscribe({
      next: profile => {
        this.profile = profile;
        this.profileSuccess = 'Vos informations ont été enregistrées.';
        this.profileForm.markAsPristine();
      },
      error: (error: HttpErrorResponse) => {
        const apiMessage = (error.error as ProfileApiError | null)?.message;
        this.profileError = apiMessage
          ? `Enregistrement impossible : ${apiMessage}`
          : `Impossible d’enregistrer vos informations (HTTP ${error.status || 'indisponible'}).`;
      }
    }));
  }
  logout(): void { this.auth.logout().subscribe({next:()=>void this.router.navigate(['/login']),error:()=>void this.router.navigate(['/login'])}); }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.menuOpen && !this.host.nativeElement.contains(event.target as Node)) this.closeMenu();
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.profileOpen) this.profileOpen = false;
    else if (this.menuOpen) this.closeMenu(true);
  }
}
