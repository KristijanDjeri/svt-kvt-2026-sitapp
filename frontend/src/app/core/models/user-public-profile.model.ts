import { UserSummary } from './conversation.model';

export interface UserPublicProfile {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  phone: string;
  profilePicture: string | null;
  about: string | null;
}

export interface BlockedUser {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  blockReason: string;
  blockDate: string;
}

export interface UserSearchOptions {
  hasPhoto?: boolean;
  activeSince?: string;
}
