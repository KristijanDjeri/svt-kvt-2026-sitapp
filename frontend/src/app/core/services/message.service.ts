import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Message, SendMessageRequest, DeliveryStatus } from '../models/message.model';

@Injectable({ providedIn: 'root' })
export class MessageService {
  private readonly http = inject(HttpClient);

  getMessages(conversationId: number, afterId?: number): Observable<Message[]> {
    let params = new HttpParams();
    if (afterId !== undefined) {
      params = params.set('afterId', afterId);
    }

    return this.http.get<Message[]>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages`,
      { params }
    );
  }

  sendMessage(conversationId: number, request: SendMessageRequest): Observable<Message> {
    return this.http.post<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages`,
      request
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
}
