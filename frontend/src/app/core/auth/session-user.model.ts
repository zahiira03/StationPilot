export type UserRole = 'ADMIN' | 'OPERATOR' | 'CASHIER';

export interface SessionUser {
  userId: number;
  username: string;
  stationId: number;
  roles: UserRole[];
  mustChangePassword: boolean;
}
