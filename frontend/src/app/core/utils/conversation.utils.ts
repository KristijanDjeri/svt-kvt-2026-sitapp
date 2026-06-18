import { ConversationListItem } from '../models/conversation.model';

export function getConversationTitle(
  conversation: ConversationListItem,
  currentUserId: number
): string {
  const others = conversation.participants.filter((p) => p.id !== currentUserId);
  return others.map((p) => `${p.firstName} ${p.lastName}`).join(', ') || 'Razgovor';
}
