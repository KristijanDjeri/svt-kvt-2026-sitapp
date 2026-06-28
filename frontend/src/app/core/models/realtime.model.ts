import { Message } from './message.model';

export type RealtimeEventType = 'MESSAGE' | 'MESSAGE_DELETED' | 'CONVERSATION_UPDATED';

export interface RealtimeEvent {
  eventType: RealtimeEventType;
  message: Message | null;
  messageId: number | null;
  conversationId: number | null;
}
