export type RegistrationStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface RegisterResponse {
  id: number;
  username: string;
  registrationStatus: RegistrationStatus;
  message: string;
}
