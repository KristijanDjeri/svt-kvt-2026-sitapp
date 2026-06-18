import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Message, SendMessageRequest } from '../models/message.model';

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
}
