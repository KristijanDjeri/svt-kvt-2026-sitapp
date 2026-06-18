export type Role = 'USER' | 'ADMIN';

export interface User {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
}
