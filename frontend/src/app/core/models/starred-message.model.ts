import { UserSummary } from './conversation.model';
import { MessageType } from './message.model';

export interface StarredMessage {
  messageId: number;
  conversationId: number;
  sender: UserSummary;
  content: string;
  type: MessageType;
  messageCreatedAt: string;
  starredAt: string;
}
