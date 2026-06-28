import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateGroupRequest, GroupResponse } from '../models/group.model';

@Injectable({ providedIn: 'root' })
export class GroupService {
  private readonly http = inject(HttpClient);

  createGroup(request: CreateGroupRequest, picture?: File | null): Observable<GroupResponse> {
    const formData = new FormData();
    formData.append('name', request.name);

    if (request.description?.trim()) {
      formData.append('description', request.description.trim());
    }

    for (const memberId of request.memberIds) {
      formData.append('memberIds', String(memberId));
    }

    if (picture) {
      formData.append('picture', picture);
    }

    return this.http.post<GroupResponse>(`${environment.apiUrl}/api/groups`, formData);
  }
}
