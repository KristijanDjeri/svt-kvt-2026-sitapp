import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/services/auth.service';
import { UserService } from '../../core/services/user.service';
import { ApiErrorResponse } from '../../core/models/api-error.model';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly auth = inject(AuthService);

  loading = false;
  errorMessage = '';
  successMessage = '';

  get user() {
    return this.auth.getUser();
  }

  form = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
    confirmPassword: ['', Validators.required]
  });

  onSubmit(): void {
    if (this.form.invalid || this.loading) {
      this.form.markAllAsTouched();
      return;
    }

    const { currentPassword, newPassword, confirmPassword } = this.form.getRawValue();

    if (newPassword !== confirmPassword) {
      this.errorMessage = 'Nove lozinke se ne poklapaju';
      this.successMessage = '';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.userService.changePassword({ currentPassword, newPassword }).subscribe({
      next: (response) => {
        this.successMessage = response.message;
        this.form.reset();
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Promena lozinke nije uspela';
        this.loading = false;
      }
    });
  }
}
