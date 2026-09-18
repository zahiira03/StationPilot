import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { TokenStorageService } from '../../../../core/auth/token-storage';
import { CashRegisterSession } from '../../../fuel-transactions/models/fuel-transaction.model';
import { CashRegisterSessionService } from '../../../fuel-transactions/services/cash-register-session.service';
import { ShopItem, ShopSale } from '../../models/shop.model';
import { ShopService } from '../../services/shop.service';
import { ShopPos } from './shop-pos';

describe('ShopPos checkout', () => {
  let fixture: ComponentFixture<ShopPos>;
  let pos: ShopPos;
  let shop: jasmine.SpyObj<ShopService>;
  const session = { id: 3, reference: 'REGISTER-3', status: 'OPEN', openedAt: '2026-09-18T08:00:00' } as CashRegisterSession;
  const item = {
    id: 4, code: 'TEST', name: 'Produit', category: 'OILS_AND_FLUIDS', sellingPrice: 67,
    stock: 10, active: true, imageSecureUrl: null
  } as ShopItem;
  const paidSale = {
    id: 5, reference: 'SALE-5', status: 'PAID', cashRegisterSessionId: 3,
    saleType: 'SHOP', fuelTransactionId: null, createdAt: '2026-09-18T08:10:00',
    paidAt: '2026-09-18T08:10:01', totalAmount: 67, amountPaid: 100, changeAmount: 33,
    lines: [], payments: []
  } as ShopSale;

  beforeEach(async () => {
    shop = jasmine.createSpyObj<ShopService>('ShopService', ['findItems', 'createSale', 'checkout']);
    shop.findItems.and.returnValue(of({ content: [{ ...item }], totalElements: 1, totalPages: 1, number: 0, size: 100 }));
    shop.createSale.and.returnValue(of({ ...paidSale, status: 'PENDING' }));
    await TestBed.configureTestingModule({
      imports: [ShopPos],
      providers: [
        provideRouter([]),
        { provide: ShopService, useValue: shop },
        { provide: CashRegisterSessionService, useValue: { findCurrent: () => of(session) } },
        { provide: TokenStorageService, useValue: { getCurrentUser: () => ({ stationId: 1 }) } }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(ShopPos);
    pos = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('resets the ticket and accepts a second sale without reloading', fakeAsync(() => {
    shop.checkout.and.returnValue(of(paidSale));
    pos.selectedCategory = 'OILS_AND_FLUIDS';
    pos.search = 'Produit';
    pos.add(pos.items[0]);
    pos.paymentForm.controls.receivedAmount.setValue(100);
    pos.checkout();
    fixture.detectChanges();

    expect(pos.cart.size).toBe(0);
    expect(pos.total).toBe(0);
    expect(pos.isSubmitting).toBeFalse();
    expect(pos.session?.id).toBe(3);
    expect(pos.items[0].stock).toBe(9);
    expect(pos.search).toBe('');
    expect(pos.selectedCategory).toBe('ALL');
    expect(pos.paymentForm.controls.receivedAmount.value).toBeNull();
    expect(fixture.nativeElement.querySelector('[role="status"]').textContent).toContain('Vente encaissée avec succès');
    expect(shop.findItems).toHaveBeenCalledTimes(1);

    pos.add(pos.items[0]);
    expect(pos.completedSale).toBeNull();
    pos.paymentForm.controls.receivedAmount.setValue(100);
    pos.checkout();
    expect(shop.createSale).toHaveBeenCalledTimes(2);
    expect(shop.checkout).toHaveBeenCalledTimes(2);
    expect(pos.items[0].stock).toBe(8);
    tick(6000);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="status"]')).toBeNull();
  }));

  it('ignores a second checkout and cart edits while payment is in progress', fakeAsync(() => {
    const payment = new Subject<ShopSale>();
    shop.checkout.and.returnValue(payment);
    pos.add(pos.items[0]);
    pos.paymentForm.controls.receivedAmount.setValue(100);
    pos.checkout();
    pos.checkout();
    pos.add(pos.items[0]);
    pos.clearCart();
    expect(pos.itemCount).toBe(1);
    expect(shop.createSale).toHaveBeenCalledTimes(1);
    payment.next(paidSale);
    payment.complete();
    expect(pos.isSubmitting).toBeFalse();
    expect(pos.cart.size).toBe(0);
    tick(6000);
  }));
});
