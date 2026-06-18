export interface PendingRegistration {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  profilePicture: string;
  createdAt: string;
}
