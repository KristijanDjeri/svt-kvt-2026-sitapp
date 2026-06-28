import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Message, SendMessageRequest, DeliveryStatus } from '../models/message.model';

@Injectable({ providedIn: 'root' })
export class MessageService {
  private readonly http = inject(HttpClient);

  getMessages(conversationId: number, afterId?: number, query?: string): Observable<Message[]> {
    let params = new HttpParams();
    const trimmedQuery = query?.trim();

    if (trimmedQuery) {
      params = params.set('q', trimmedQuery);
      if (afterId !== undefined) {
        params = params.set('afterId', afterId);
      }
    } else if (afterId !== undefined) {
      params = params.set('afterId', afterId);
    }

    return this.http.get<Message[]>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages`,
      { params }
    );
  }

  searchMessages(conversationId: number, query: string): Observable<Message[]> {
    return this.getMessages(conversationId, undefined, query);
  }

  sendMessage(conversationId: number, request: SendMessageRequest): Observable<Message> {
    return this.http.post<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages`,
      request
    );
  }

  sendVoiceMessage(
    conversationId: number,
    audio: Blob,
    durationSeconds: number,
    replyToId?: number
  ): Observable<Message> {
    const formData = new FormData();
    formData.append('audio', audio, 'voice.webm');
    formData.append('durationSeconds', String(durationSeconds));
    if (replyToId !== undefined) {
      formData.append('replyToId', String(replyToId));
    }

    return this.http.post<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/voice`,
      formData
    );
  }

  updateMessageStatus(
    conversationId: number,
    messageId: number,
    status: DeliveryStatus
  ): Observable<Message> {
    return this.http.patch<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}/status`,
      { status }
    );
  }

  addReaction(conversationId: number, messageId: number, emoji: string): Observable<Message> {
    return this.http.post<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}/reactions`,
      { emoji }
    );
  }

  removeReaction(conversationId: number, messageId: number, emoji: string): Observable<Message> {
    const params = new HttpParams().set('emoji', emoji);
    return this.http.delete<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}/reactions`,
      { params }
    );
  }

  deleteMessage(conversationId: number, messageId: number): Observable<void> {
    return this.http.delete<void>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}`
    );
  }
}
