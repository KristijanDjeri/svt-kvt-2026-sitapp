import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/services/auth.service';
import { UserService } from '../../core/services/user.service';
import { UserProfile } from '../../core/models/user-profile.model';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';
import { ProfilePictureComponent } from '../../shared/profile-picture/profile-picture.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule, ProfilePictureComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly auth = inject(AuthService);

  profile: UserProfile | null = null;
  profileLoading = false;
  profileSaving = false;
  profileErrorMessage = '';
  profileSuccessMessage = '';
  profilePicture: File | null = null;

  passwordLoading = false;
  passwordErrorMessage = '';
  passwordSuccessMessage = '';

  profileForm = this.fb.nonNullable.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    phone: ['', [Validators.required, Validators.maxLength(30)]],
    email: ['', [Validators.required, Validators.email]],
    about: ['', Validators.maxLength(500)]
  });

  passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
    confirmPassword: ['', Validators.required]
  });

  ngOnInit(): void {
    this.loadProfile();
  }

  loadProfile(): void {
    this.profileLoading = true;
    this.profileErrorMessage = '';

    this.userService.getProfile().subscribe({
      next: (profile) => {
        this.profile = profile;
        this.profileForm.reset({
          firstName: profile.firstName,
          lastName: profile.lastName,
          phone: profile.phone,
          email: profile.email,
          about: profile.about ?? ''
        });
        this.profileLoading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.profileErrorMessage = getApiErrorMessage(err, 'Učitavanje profila nije uspelo');
        this.profileLoading = false;
      }
    });
  }

  onProfilePictureSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.profilePicture = input.files?.[0] ?? null;
  }

  saveProfile(): void {
    if (this.profileForm.invalid || this.profileSaving) {
      this.profileForm.markAllAsTouched();
      return;
    }

    this.profileSaving = true;
    this.profileErrorMessage = '';
    this.profileSuccessMessage = '';

    this.userService.updateProfile(this.profileForm.getRawValue(), this.profilePicture).subscribe({
      next: (profile) => {
        this.profile = profile;
        this.profilePicture = null;
        this.profileSaving = false;
        this.profileSuccessMessage = 'Profil je uspešno ažuriran.';

        const currentUser = this.auth.getUser();
        if (currentUser) {
          this.auth.updateStoredUser({
            ...currentUser,
            firstName: profile.firstName,
            lastName: profile.lastName,
            email: profile.email,
            phone: profile.phone,
            profilePicture: profile.profilePicture,
            about: profile.about
          });
        }
      },
      error: (err: HttpErrorResponse) => {
        this.profileErrorMessage = getApiErrorMessage(err, 'Ažuriranje profila nije uspelo');
        this.profileSaving = false;
      }
    });
  }

  onPasswordSubmit(): void {
    if (this.passwordForm.invalid || this.passwordLoading) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const { currentPassword, newPassword, confirmPassword } = this.passwordForm.getRawValue();

    if (newPassword !== confirmPassword) {
      this.passwordErrorMessage = 'Nove lozinke se ne poklapaju';
      this.passwordSuccessMessage = '';
      return;
    }

    this.passwordLoading = true;
    this.passwordErrorMessage = '';
    this.passwordSuccessMessage = '';

    this.userService.changePassword({ currentPassword, newPassword }).subscribe({
      next: (response) => {
        this.passwordSuccessMessage = response.message;
        this.passwordForm.reset();
        this.passwordLoading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.passwordErrorMessage = getApiErrorMessage(err, 'Promena lozinke nije uspela');
        this.passwordLoading = false;
      }
    });
  }

  avatarInitials(): string {
    const profile = this.profile;
    if (!profile) {
      return '?';
    }

    const first = profile.firstName.charAt(0) || '';
    const last = profile.lastName.charAt(0) || '';
    return (first + last).toUpperCase() || profile.username.charAt(0).toUpperCase();
  }
}
