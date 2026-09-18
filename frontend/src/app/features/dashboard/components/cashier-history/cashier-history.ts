import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { finalize, Subscription } from 'rxjs';
import { CashRegisterSession, PageResponse, PaymentMethod } from '../../../fuel-transactions/models/fuel-transaction.model';
import { CashRegisterSessionService } from '../../../fuel-transactions/services/cash-register-session.service';
import { ShopSale } from '../../../shop/models/shop.model';
import { ShopService } from '../../../shop/services/shop.service';

@Component({
  selector: 'app-cashier-history',
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './cashier-history.html',
  styleUrl: './cashier-history.scss'
})
export class CashierHistory implements OnInit, OnDestroy {
  private readonly registers = inject(CashRegisterSessionService);
  private readonly shop = inject(ShopService);
  private sessionsRequest?: Subscription;
  private salesRequest?: Subscription;
  sessions: CashRegisterSession[] = [];
  selectedSession: CashRegisterSession | null = null;
  salesPage: PageResponse<ShopSale> | null = null;
  sessionsPage = -1;
  sessionsTotalPages = 0;
  isLoadingSessions = false;
  isLoadingSales = false;
  sessionsError = '';
  salesError = '';

  ngOnInit(): void { this.loadSessions(); }
  ngOnDestroy(): void { this.sessionsRequest?.unsubscribe(); this.salesRequest?.unsubscribe(); }

  loadSessions(): void {
    if (this.isLoadingSessions) return;
    this.isLoadingSessions = true;
    this.sessionsError = '';
    this.sessionsRequest = this.registers.findMine(this.sessionsPage + 1)
      .pipe(finalize(() => this.isLoadingSessions = false)).subscribe({
        next: (page) => {
          this.sessions = [...this.sessions, ...page.content];
          this.sessionsPage = page.number;
          this.sessionsTotalPages = page.totalPages;
          if (!this.selectedSession && this.sessions.length) {
            this.selectSession((this.sessions.find(session => session.status === 'OPEN') ?? this.sessions[0]).id);
          }
        },
        error: () => this.sessionsError = 'Impossible de charger vos sessions de caisse.'
      });
  }

  selectSession(id: number): void {
    this.selectedSession = this.sessions.find(session => session.id === id) ?? null;
    this.loadSales();
  }

  loadSales(page = 0): void {
    this.salesRequest?.unsubscribe();
    this.salesPage = null;
    this.salesError = '';
    if (!this.selectedSession) return;
    this.isLoadingSales = true;
    this.salesRequest = this.shop.findPaidBySession(this.selectedSession.id, page)
      .pipe(finalize(() => this.isLoadingSales = false)).subscribe({
        next: (result) => this.salesPage = result,
        error: () => this.salesError = 'Impossible de charger les ventes de cette session.'
      });
  }

  paymentLabel(method: PaymentMethod): string {
    return { CASH: 'Espèces', CARD: 'Carte', MOBILE: 'Mobile' }[method];
  }
}
