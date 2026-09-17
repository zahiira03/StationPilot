import { PageResponse, PaymentMethod } from '../../fuel-transactions/models/fuel-transaction.model';

export type ShopItemCategory = 'BEVERAGES' | 'SNACKS' | 'CAR_CARE' | 'OILS_AND_FLUIDS' | 'ACCESSORIES' | 'OTHER';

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
}

export interface ShopCheckoutPayment {
  paymentMethod: PaymentMethod;
  amount: number;
  externalReference: string | null;
}

export type ShopItemPage = PageResponse<ShopItem>;
