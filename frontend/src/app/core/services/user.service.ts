import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminActionResponse } from '../models/admin-action.model';
import { ChangePasswordRequest } from '../models/change-password-request.model';
import { UserSummary } from '../models/conversation.model';
import { UpdateProfileRequest, UserProfile } from '../models/user-profile.model';
import { UserPublicProfile, UserSearchOptions } from '../models/user-public-profile.model';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  getProfile(): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${environment.apiUrl}/api/users/me`);
  }

  updateProfile(request: UpdateProfileRequest, profilePicture?: File | null): Observable<UserProfile> {
    const formData = new FormData();
    formData.append('firstName', request.firstName.trim());
    formData.append('lastName', request.lastName.trim());
    formData.append('phone', request.phone.trim());
    formData.append('email', request.email.trim());
    formData.append('about', request.about.trim());

    if (profilePicture) {
      formData.append('profilePicture', profilePicture);
    }

    return this.http.patch<UserProfile>(`${environment.apiUrl}/api/users/me`, formData);
  }

  searchUsers(query: string, options: UserSearchOptions = {}): Observable<UserSummary[]> {
    let params = new HttpParams().set('q', query);
    if (options.hasPhoto) {
      params = params.set('hasPhoto', 'true');
    }
    if (options.activeSince) {
      params = params.set('activeSince', options.activeSince);
    }

    return this.http.get<UserSummary[]>(`${environment.apiUrl}/api/users/search`, { params });
  }

  getPublicProfile(userId: number): Observable<UserPublicProfile> {
    return this.http.get<UserPublicProfile>(`${environment.apiUrl}/api/users/${userId}/profile`);
  }

  changePassword(request: ChangePasswordRequest): Observable<AdminActionResponse> {
    return this.http.patch<AdminActionResponse>(
      `${environment.apiUrl}/api/users/me/password`,
      request
    );
  }
}
