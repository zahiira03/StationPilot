export type TransactionType = 'VOLUME' | 'AMOUNT';
export type TransactionStatus = 'CREATED' | 'DISPENSING' | 'DISPENSED' | 'CANCELLED';
export type SaleStatus = 'PAYMENT_PENDING' | 'PARTIALLY_PAID' | 'PAID' | 'UNPAID';
export type PaymentMethod = 'CASH' | 'CARD' | 'MOBILE';

export interface FuelTransaction {
  id: number;
  nozzleId: number;
  pumpId: number;
  tankId: number;
  gradeId: number;
  operatorId: number;
  operatorName?: string;
  saleReference?: string | null;
  saleId: number | null;
  nozzleCode: string;
  pumpCode: string;
  tankCode: string;
  gradeName: string;
  operationKey: string;
  cancellationReason: string | null;
  transactionType: TransactionType;
  transactionStatus: TransactionStatus;
  requestedVolume: number | null;
  requestedAmount: number | null;
  authorizedVolume: number;
  actualVolume: number | null;
  unitPrice: number;
  amount: number | null;
  saleStatus: SaleStatus | null;
  amountPaid: number | null;
  reducedToAvailable: boolean;
  createdAt: string;
  startedAt: string | null;
  dispensedAt: string | null;
  cancelledAt: string | null;
}

export interface SalePayment {
  id: number;
  paymentMethod: PaymentMethod;
  status: 'PENDING' | 'COMPLETED' | 'FAILED' | 'REFUNDED';
  amount: number;
  externalReference: string | null;
  paidAt: string | null;
  cashReceived: number | null;
  changeGiven: number;
  failureReason: string | null;
}

export interface FuelSale {
  id: number;
  status: SaleStatus;
  totalAmount: number;
  amountPaid: number;
  changeAmount: number;
  payments: SalePayment[];
}

export interface CashRegisterSession {
  id: number;
  reference: string;
  stationId: number;
  cashierId: number;
  status: 'OPEN' | 'CLOSED';
  openingBalance: number;
  expectedClosingBalance: number | null;
  actualClosingBalance: number | null;
  difference: number | null;
  openedAt: string;
  closedAt: string | null;
}

export interface FuelTransactionCreateRequest {
  nozzleId: number;
  transactionType: TransactionType;
  requestedVolume: number | null;
  requestedAmount: number | null;
  acceptMaximumAvailable: boolean;
  operationKey: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
