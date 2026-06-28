export interface UserProfile {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  profilePicture: string | null;
  about: string | null;
}

export interface UpdateProfileRequest {
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  about: string;
}
