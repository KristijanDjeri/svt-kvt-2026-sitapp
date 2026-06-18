import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminActionResponse } from '../models/admin-action.model';
import { BlockUserRequest } from '../models/block-user-request.model';
import { PendingRegistration } from '../models/pending-registration.model';
import { UserSummary } from '../models/conversation.model';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  getPendingRegistrations(): Observable<PendingRegistration[]> {
    return this.http.get<PendingRegistration[]>(
      `${environment.apiUrl}/api/admin/registrations`
    );
  }

  getUsers(): Observable<UserSummary[]> {
    return this.http.get<UserSummary[]>(`${environment.apiUrl}/api/admin/users`);
  }

  approveRegistration(id: number): Observable<AdminActionResponse> {
    return this.http.post<AdminActionResponse>(
      `${environment.apiUrl}/api/admin/registrations/${id}/approve`,
      {}
    );
  }

  rejectRegistration(id: number): Observable<AdminActionResponse> {
    return this.http.post<AdminActionResponse>(
      `${environment.apiUrl}/api/admin/registrations/${id}/reject`,
      {}
    );
  }

  blockUser(userId: number, request: BlockUserRequest): Observable<AdminActionResponse> {
    return this.http.post<AdminActionResponse>(
      `${environment.apiUrl}/api/admin/users/${userId}/block`,
      request
    );
  }
}
