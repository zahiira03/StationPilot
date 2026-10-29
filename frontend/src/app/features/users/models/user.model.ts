export type UserRole = 'ADMIN' | 'OPERATOR' | 'CASHIER';
export type UserStatus = 'ACTIVE' | 'INACTIVE';

export interface AppUser {
  id: number;
  code: string;
  firstName: string;
  lastName: string;
  username: string;
  email: string;
  phone: string | null;
  role: UserRole;
  userStatus: UserStatus;
  stationId: number;
  stationName: string;
  address: UserAddress;
}

export interface UserAddress {
  street: string;
  city: string;
  country: string;
}

export interface OwnProfileUpdate {
  phone: string | null;
  address: UserAddress;
}

export interface AppUserRequest {
  firstName: string;
  lastName: string;
  username: string;
  email: string | null;
  phone: string | null;
  password: string;
  role: UserRole;
  stationId: number;
  address: {
    street: string;
    city: string;
    country: string;
  };
}
