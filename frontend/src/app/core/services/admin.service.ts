import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminActionResponse } from '../models/admin-action.model';
import { PendingRegistration } from '../models/pending-registration.model';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  getPendingRegistrations(): Observable<PendingRegistration[]> {
    return this.http.get<PendingRegistration[]>(
      `${environment.apiUrl}/api/admin/registrations`
    );
  }

  approveRegistration(id: number): Observable<AdminActionResponse> {
    return this.http.post<AdminActionResponse>(
      `${environment.apiUrl}/api/admin/registrations/${id}/approve`,
      {}
    );
  }
}
