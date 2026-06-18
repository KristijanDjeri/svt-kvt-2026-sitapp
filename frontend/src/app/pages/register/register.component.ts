import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ApiErrorResponse } from '../../core/models/api-error.model';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.css'
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);

  loading = false;
  errorMessage = '';
  successMessage = '';
  profilePicture: File | null = null;

  form = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email]],
    phone: ['', Validators.maxLength(30)]
  });

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.profilePicture = input.files?.[0] ?? null;
  }

  onSubmit(): void {
    if (this.form.invalid || this.loading) {
      this.form.markAllAsTouched();
      return;
    }

    if (!this.profilePicture) {
      this.errorMessage = 'Profilna slika je obavezna';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    const { phone, ...rest } = this.form.getRawValue();

    this.auth.register({ ...rest, phone: phone || undefined }, this.profilePicture).subscribe({
      next: (response) => {
        this.successMessage = response.message;
        this.form.reset();
        this.profilePicture = null;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Registracija nije uspela';
        this.loading = false;
      },
      complete: () => {
        this.loading = false;
      }
    });
  }
}
