export type SupplySection = 'suppliers' | 'receipts' | 'movements' | 'measures' | 'alerts';
export interface Page<T> { content: T[]; totalPages: number; totalElements: number; }
export interface Supplier {
  id: number; code: string; companyName: string; name: string; contactPerson: string;
  phone: string; email: string; taxIdentifier: string; notes: string;
  supplierStatus: string; address: { street: string; city: string; country: string } | null;
}
export interface Tank { id: number; code: string; gradeName: string; currentStock: number; usableCapacity: number; operationalStatus: string; }
export interface ReceptionDetail {
  id: number; tankId: number; tankCode: string; gradeName: string; documentQuantity: number;
  measuredQuantity: number | null; differencePercentage: number | null; withinTolerance: boolean | null;
  detailStatus: string; beforeMeasureId: number | null; afterMeasureId: number | null;
}
export interface Receipt {
  id: number; code: string; supplierName: string; supplierDeliveryNote: string; truckPlateNumber: string;
  deliveryStatus: string; createdAt: string; issueReport: string; decisionReason: string;
  receptionDetails: ReceptionDetail[];
}
export interface Measure {
  id: number; tankId: number; tankCode: string; measuredStock: number; theoreticalStock: number;
  temperature?: number | null; waterLevel?: number | null; difference: number; measuredAt: string; measureStatus: string; remark: string; invalidationReason: string;
}
export interface Movement {
  id: number; tankId: number | null; shopItemId: number | null; movementType: string; quantity: number;
  stockBefore: number; stockAfter: number; reference: string; reason: string; createdAt: string;
}
export interface Alert {
  id: number; tankCode: string; title: string; message: string; alertStatus: string; alertType: string;
  observedValue?: number; expectedValue?: number; unit?: string; sourceMeasureId?: number | null; alertSeverity: string; createdAt: string; investigationNote: string; resolutionComment: string;
}
