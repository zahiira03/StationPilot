import { PageResponse, PaymentMethod, SalePayment } from '../../fuel-transactions/models/fuel-transaction.model';

export type ShopItemCategory = string;
export interface ShopCategory { id: number; code: string; name: string; stationId: number; }

export interface ShopItem {
  id: number;
  code: string;
  name: string;
  category: ShopItemCategory;
  sellingPrice: number;
  stock: number;
  minimumStock: number;
  active: boolean;
  lowStock: boolean;
  imagePublicId: string | null;
  imageVersion: number | null;
  imageSecureUrl: string | null;
  imageAltText: string | null;
  stationId: number;
  createdAt: string;
  updatedAt: string;
}

export interface ShopItemCreateRequest {
  code: string;
  name: string;
  category: ShopItemCategory;
  sellingPrice: number;
  initialStock: number;
  minimumStock: number;
  stationId: number;
}

export interface ShopItemUpdateRequest {
  code: string;
  name: string;
  category: ShopItemCategory;
  sellingPrice: number;
  minimumStock: number;
  active: boolean;
}

export interface ShopSale {
  id: number;
  reference: string;
  status: string;
  totalAmount: number;
  amountPaid: number;
  changeAmount: number;
  cashRegisterSessionId: number;
  saleType: 'SHOP' | 'FUEL';
  fuelTransactionId: number | null;
  createdAt: string;
  paidAt: string | null;
  lines: ShopSaleLine[];
  payments: SalePayment[];
}

export interface ShopSaleLine {
  id: number;
  shopItemId: number;
  itemCode: string;
  itemName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface ShopCheckoutPayment {
  paymentMethod: PaymentMethod;
  amount: number;
  externalReference: string | null;
}

export type ShopItemPage = PageResponse<ShopItem>;
