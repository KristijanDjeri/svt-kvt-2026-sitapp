import { UserSummary } from './conversation.model';

export type MessageType = 'TEXT' | 'VOICE' | 'SYSTEM';

export type DeliveryStatus = 'SENT' | 'DELIVERED' | 'READ';

export interface MessagePreview {
  id: number;
  sender: UserSummary;
  content: string;
}

/** @deprecated Use MessagePreview */
export type ReplyPreview = MessagePreview;

export interface ReactionSummary {
  emoji: string;
  count: number;
  reactedByCurrentUser: boolean;
}

export interface Message {
  id: number;
  conversationId: number;
  sender: UserSummary;
  content: string;
  type: MessageType;
  replyTo: MessagePreview | null;
  forwardedFrom: MessagePreview | null;
  reactions: ReactionSummary[];
  starred: boolean;
  audioFileId: string | null;
  audioDurationSeconds: number | null;
  createdAt: string;
  deliveryStatus: DeliveryStatus | null;
}

export interface SendMessageRequest {
  content: string;
  replyToId?: number;
  forwardedFromId?: number;
}
