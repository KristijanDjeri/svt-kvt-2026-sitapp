import { GroupSummary } from './group.model';

export type ConversationType = 'DIRECT' | 'GROUP';

export interface UserSummary {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  profilePicture: string | null;
}

export interface LastMessagePreview {
  id: number;
  content: string;
  type: string;
  createdAt: string;
  sender: UserSummary;
}

export interface ConversationListItem {
  id: number;
  type: ConversationType;
  createdAt: string;
  lastMessageAt: string | null;
  participants: UserSummary[];
  lastMessage: LastMessagePreview | null;
  unreadCount: number;
  group: GroupSummary | null;
}

export interface ConversationResponse {
  id: number;
  type: ConversationType;
  createdAt: string;
  participants: UserSummary[];
}
