import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ConversationListItem } from '../models/conversation.model';

@Injectable({ providedIn: 'root' })
export class ConversationService {
  private readonly http = inject(HttpClient);

  listConversations(): Observable<ConversationListItem[]> {
    return this.http.get<ConversationListItem[]>(
      `${environment.apiUrl}/api/conversations`
    );
  }
}
