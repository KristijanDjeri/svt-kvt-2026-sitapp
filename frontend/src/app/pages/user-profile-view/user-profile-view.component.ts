import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { UserService } from '../../core/services/user.service';
import { UserPublicProfile } from '../../core/models/user-public-profile.model';
import { ProfilePictureComponent } from '../../shared/profile-picture/profile-picture.component';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-user-profile-view',
  standalone: true,
  imports: [RouterLink, ProfilePictureComponent],
  templateUrl: './user-profile-view.component.html',
  styleUrl: './user-profile-view.component.css'
})
export class UserProfileViewComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly userService = inject(UserService);
  private readonly auth = inject(AuthService);

  profile: UserPublicProfile | null = null;
  loading = false;
  errorMessage = '';

  get isOwnProfile(): boolean {
    return this.profile?.id === this.auth.getUser()?.id;
  }

  ngOnInit(): void {
    const userId = Number(this.route.snapshot.paramMap.get('userId'));
    if (!userId) {
      this.errorMessage = 'Neispravan korisnik';
      return;
    }

    this.loading = true;
    this.userService.getPublicProfile(userId).subscribe({
      next: (profile) => {
        this.profile = profile;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje profila nije uspelo');
        this.loading = false;
      }
    });
  }

  avatarInitials(): string {
    if (!this.profile) {
      return '?';
    }

    const first = this.profile.firstName.charAt(0) || '';
    const last = this.profile.lastName.charAt(0) || '';
    return (first + last).toUpperCase() || this.profile.username.charAt(0).toUpperCase();
  }
}
