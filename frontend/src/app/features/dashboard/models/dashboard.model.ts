export interface FuelKpis {
  fuelCollectedAmountMad: number;
  volumeLiters: number;
  transactionCount: number;
  hourlySales: HourlySalePoint[];
  salesBreakdown: SalesBreakdownItem[];
}

export interface HourlySalePoint { hour: number; fuelAmountMad: number; shopAmountMad: number; }
export interface SalesBreakdownItem { label: string; amountMad: number; }

export interface DashboardTank {
  id: number; name: string; code: string; gradeName: string;
  currentStock: number; capacity: number;
}
export interface TopProduct { productId: number; name: string; quantity: number; amountMad: number; }
