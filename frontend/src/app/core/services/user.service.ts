import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminActionResponse } from '../models/admin-action.model';
import { ChangePasswordRequest } from '../models/change-password-request.model';
import { UserSummary } from '../models/conversation.model';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  searchUsers(query: string): Observable<UserSummary[]> {
    const params = new HttpParams().set('q', query);
    return this.http.get<UserSummary[]>(`${environment.apiUrl}/api/users/search`, { params });
  }

  changePassword(request: ChangePasswordRequest): Observable<AdminActionResponse> {
    return this.http.patch<AdminActionResponse>(
      `${environment.apiUrl}/api/users/me/password`,
      request
    );
  }
}
