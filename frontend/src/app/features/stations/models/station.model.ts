export interface Address {
  street: string;
  city: string;
  country: string;
}

export interface Station {
  id: number;
  code: string;
  name: string;
  address: Address;
  tankCount: number;
  pumpCount: number;
  userCount: number;
  createdByUserId: number | null;
}