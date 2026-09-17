import { Address } from './station.model';

export interface StationRequest {
  code: string;
  name: string;
  address: Address;
}