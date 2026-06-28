import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Message } from '../models/message.model';
import { StarredMessage } from '../models/starred-message.model';

@Injectable({ providedIn: 'root' })
export class StarredMessageService {
  private readonly http = inject(HttpClient);

  listStarredMessages(): Observable<StarredMessage[]> {
    return this.http.get<StarredMessage[]>(`${environment.apiUrl}/api/starred-messages`);
  }

  starMessage(conversationId: number, messageId: number): Observable<Message> {
    return this.http.post<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}/star`,
      {}
    );
  }

  unstarMessage(conversationId: number, messageId: number): Observable<Message> {
    return this.http.delete<Message>(
      `${environment.apiUrl}/api/conversations/${conversationId}/messages/${messageId}/star`
    );
  }
}
