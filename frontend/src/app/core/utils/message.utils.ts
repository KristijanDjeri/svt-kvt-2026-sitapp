export const VOICE_MESSAGE_LABEL = '🎤 Glasovna poruka';

export function messagePreviewText(
  content: string,
  type: string,
  maxLength = 80
): string {
  const text = type === 'VOICE' ? VOICE_MESSAGE_LABEL : content.trim();
  if (text.length <= maxLength) {
    return text;
  }

  return `${text.slice(0, maxLength)}…`;
}
