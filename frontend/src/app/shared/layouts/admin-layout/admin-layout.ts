import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  LucideBell, LucideBuilding2, LucideChevronDown, LucideDroplets, LucideFuel,
  LucideGauge, LucideLayoutDashboard, LucideLogOut, LucideMenu, LucidePackage,
  LucideReceiptText, LucideShoppingCart, LucideUsers, LucideX
} from '@lucide/angular';

import { UserRole } from '../../../core/auth/session-user.model';
import { TokenStorageService } from '../../../core/auth/token-storage';

@Component({
  selector: 'app-admin-layout',
  imports: [
    RouterLink, RouterLinkActive, RouterOutlet, LucideBell, LucideBuilding2,
    LucideChevronDown, LucideDroplets, LucideFuel, LucideGauge, LucideLayoutDashboard,
    LucideLogOut, LucideMenu, LucidePackage, LucideReceiptText,
    LucideShoppingCart, LucideUsers, LucideX
  ],
  templateUrl: './admin-layout.html',
  styleUrl: './admin-layout.scss'
})
export class AdminLayout {
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly router = inject(Router);

  readonly user = this.tokenStorage.getCurrentUser();
  menuOpen = false;

  get roleLabel(): string {
    const role = this.user?.roles[0];
    return role === 'ADMIN' ? 'Administrateur' : role === 'OPERATOR' ? 'Opérateur' : 'Caissier';
  }

  get initials(): string {
    return (this.user?.username ?? 'SP').slice(0, 2).toUpperCase();
  }

  get stationLabel(): string {
    return this.hasRole('ADMIN') ? 'Vue multi-stations' : `Station ${this.user?.stationId ?? '—'}`;
  }

  hasRole(...roles: UserRole[]): boolean {
    return roles.some((role) => this.user?.roles.includes(role));
  }

  closeMenu(): void { this.menuOpen = false; }
  toggleMenu(): void { this.menuOpen = !this.menuOpen; }

  logout(): void {
    this.tokenStorage.clear();
    void this.router.navigate(['/login']);
  }
}
