export type PumpStatus =
  | 'ACTIVE'
  | 'INACTIVE'
  | 'MAINTENANCE';

export interface Pump {
  id: number;
  code: string;
  name: string | null;
  serialNumber: string | null;
  totalDispensedVolume: number;
  islandCode: string;
  pumpStatus: PumpStatus;
  stationId: number;
  stationCode: string;
  stationName: string;
}

export interface PumpSummary {
  id: number;
  code: string;
  name: string | null;
  pumpStatus: PumpStatus;
}

export interface IslandPumps {
  islandCode: string;
  pumps: PumpSummary[];
}

export interface PumpRequest {
  code: string;
  name: string | null;
  serialNumber: string | null;
  islandCode: string;
  stationId: number;
}

export interface PumpStatusRequest {
  pumpStatus: PumpStatus;
}