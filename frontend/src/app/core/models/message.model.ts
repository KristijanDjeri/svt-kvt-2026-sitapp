import { UserSummary } from './conversation.model';

export type MessageType = 'TEXT' | 'VOICE' | 'SYSTEM';

export type DeliveryStatus = 'SENT' | 'DELIVERED' | 'READ';

export interface Message {
  id: number;
  conversationId: number;
  sender: UserSummary;
  content: string;
  type: MessageType;
  createdAt: string;
  deliveryStatus: DeliveryStatus | null;
}

export interface SendMessageRequest {
  content: string;
}
