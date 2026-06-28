import { UserSummary } from './conversation.model';

export type MessageType = 'TEXT' | 'VOICE' | 'SYSTEM';

export type DeliveryStatus = 'SENT' | 'DELIVERED' | 'READ';

export interface ReplyPreview {
  id: number;
  sender: UserSummary;
  content: string;
}

export interface Message {
  id: number;
  conversationId: number;
  sender: UserSummary;
  content: string;
  type: MessageType;
  replyTo: ReplyPreview | null;
  createdAt: string;
  deliveryStatus: DeliveryStatus | null;
}

export interface SendMessageRequest {
  content: string;
  replyToId?: number;
}
