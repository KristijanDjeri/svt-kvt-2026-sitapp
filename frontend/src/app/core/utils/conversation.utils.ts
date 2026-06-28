import { ConversationListItem } from '../models/conversation.model';

export function getConversationTitle(
  conversation: ConversationListItem,
  currentUserId: number
): string {
  if (conversation.type === 'GROUP' && conversation.group) {
    return conversation.group.name;
  }

  const others = conversation.participants.filter((p) => p.id !== currentUserId);
  return others.map((p) => `${p.firstName} ${p.lastName}`).join(', ') || 'Razgovor';
}

export function getGroupInitials(name: string): string {
  const trimmed = name.trim();
  if (!trimmed) {
    return 'G';
  }

  const parts = trimmed.split(/\s+/).filter(Boolean);
  if (parts.length >= 2) {
    return `${parts[0].charAt(0)}${parts[1].charAt(0)}`.toUpperCase();
  }

  return trimmed.slice(0, 2).toUpperCase();
}
