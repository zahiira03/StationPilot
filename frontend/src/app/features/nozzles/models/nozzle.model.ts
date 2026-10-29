export type NozzleStatus =
  | 'IDLE'
  | 'FUELLING'
  | 'OUT_OF_SERVICE';

export interface Nozzle {
  id: number;
  code: string;
  nozzleStatus: NozzleStatus;
  serialNumber: string | null;
  flowRate: number;
  totalDispensedVolume: number;
  lastMaintenanceDate: string | null;
  pumpId: number;
  pumpCode: string;
  tankId: number;
  tankCode: string;
  gradeId: number;
  gradeName: string;
  gradePricePerLiter: number;
}

export interface NozzleSummary {
  id: number;
  code: string;
  nozzleStatus: NozzleStatus;
  flowRate: number;
  tankId: number;
  tankCode: string;
  gradeId: number;
  gradeName: string;
}

export interface NozzleRequest {
  code: string;
  serialNumber: string | null;
  flowRate: number;
  pumpId: number;
  gradeId: number;
  tankId?: number;
}
