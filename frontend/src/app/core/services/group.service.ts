import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CreateGroupRequest,
  GroupMemberRole,
  GroupResponse,
  UpdateGroupRequest
} from '../models/group.model';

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

  getGroupByConversation(conversationId: number): Observable<GroupResponse> {
    return this.http.get<GroupResponse>(
      `${environment.apiUrl}/api/groups/by-conversation/${conversationId}`
    );
  }

  addMember(groupId: number, userId: number): Observable<GroupResponse> {
    return this.http.post<GroupResponse>(`${environment.apiUrl}/api/groups/${groupId}/members`, {
      userId
    });
  }

  removeMember(groupId: number, userId: number): Observable<GroupResponse> {
    return this.http.delete<GroupResponse>(
      `${environment.apiUrl}/api/groups/${groupId}/members/${userId}`
    );
  }

  updateMemberRole(
    groupId: number,
    userId: number,
    role: GroupMemberRole
  ): Observable<GroupResponse> {
    return this.http.patch<GroupResponse>(
      `${environment.apiUrl}/api/groups/${groupId}/members/${userId}/role`,
      { role }
    );
  }

  updateGroup(
    groupId: number,
    request: UpdateGroupRequest,
    picture?: File | null
  ): Observable<GroupResponse> {
    const formData = new FormData();
    formData.append('name', request.name.trim());
    formData.append('description', request.description.trim());

    if (picture) {
      formData.append('picture', picture);
    }

    return this.http.patch<GroupResponse>(`${environment.apiUrl}/api/groups/${groupId}`, formData);
  }
}
