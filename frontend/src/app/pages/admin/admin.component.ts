import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { AdminService } from '../../core/services/admin.service';
import { PendingRegistration } from '../../core/models/pending-registration.model';
import { ApiErrorResponse } from '../../core/models/api-error.model';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private readonly adminService = inject(AdminService);

  pending: PendingRegistration[] = [];
  loading = false;
  approvingId: number | null = null;
  errorMessage = '';
  successMessage = '';

  ngOnInit(): void {
    this.loadPending();
  }

  loadPending(): void {
    this.loading = true;
    this.errorMessage = '';

    this.adminService.getPendingRegistrations().subscribe({
      next: (registrations) => {
        this.pending = registrations;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Učitavanje registracija nije uspelo';
        this.loading = false;
      }
    });
  }

  approve(id: number): void {
    this.approvingId = id;
    this.errorMessage = '';
    this.successMessage = '';

    this.adminService.approveRegistration(id).subscribe({
      next: (response) => {
        this.successMessage = response.message;
        this.pending = this.pending.filter((r) => r.id !== id);
        this.approvingId = null;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Odobravanje nije uspelo';
        this.approvingId = null;
      }
    });
  }
}
