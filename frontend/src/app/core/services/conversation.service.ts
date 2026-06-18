import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ConversationListItem, ConversationResponse } from '../models/conversation.model';

@Injectable({ providedIn: 'root' })
export class ConversationService {
  private readonly http = inject(HttpClient);

  listConversations(): Observable<ConversationListItem[]> {
    return this.http.get<ConversationListItem[]>(
      `${environment.apiUrl}/api/conversations`
    );
  }

  startConversation(participantId: number): Observable<ConversationResponse> {
    return this.http.post<ConversationResponse>(
      `${environment.apiUrl}/api/conversations`,
      { participantId }
    );
  }
}
