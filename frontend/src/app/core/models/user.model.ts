export type Role = 'USER' | 'ADMIN';

export interface User {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  profilePicture?: string | null;
  about?: string | null;
  role: Role;
}
