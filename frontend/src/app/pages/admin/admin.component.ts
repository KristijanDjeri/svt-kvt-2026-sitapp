import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AdminService } from '../../core/services/admin.service';
import { PendingRegistration } from '../../core/models/pending-registration.model';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly fb = inject(FormBuilder);

  pending: PendingRegistration[] = [];
  loading = false;
  actionId: number | null = null;
  actionType: 'approve' | 'reject' | null = null;
  approvalError = '';
  approvalSuccess = '';

  blocking = false;
  blockError = '';
  blockSuccess = '';

  blockForm = this.fb.nonNullable.group({
    userId: ['', [Validators.required, Validators.pattern(/^\d+$/)]],
    reason: ['', [Validators.required, Validators.maxLength(500)]]
  });

  ngOnInit(): void {
    this.loadPending();
  }

  loadPending(): void {
    this.loading = true;
    this.approvalError = '';

    this.adminService.getPendingRegistrations().subscribe({
      next: (registrations) => {
        this.pending = registrations;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.approvalError = getApiErrorMessage(err, 'Učitavanje registracija nije uspelo');
        this.loading = false;
      }
    });
  }

  approve(id: number): void {
    this.actionId = id;
    this.actionType = 'approve';
    this.approvalError = '';
    this.approvalSuccess = '';

    this.adminService.approveRegistration(id).subscribe({
      next: (response) => {
        this.approvalSuccess = response.message;
        this.pending = this.pending.filter((r) => r.id !== id);
        this.actionId = null;
        this.actionType = null;
      },
      error: (err: HttpErrorResponse) => {
        this.approvalError = getApiErrorMessage(err, 'Odobravanje nije uspelo');
        this.actionId = null;
        this.actionType = null;
      }
    });
  }

  reject(id: number): void {
    this.actionId = id;
    this.actionType = 'reject';
    this.approvalError = '';
    this.approvalSuccess = '';

    this.adminService.rejectRegistration(id).subscribe({
      next: (response) => {
        this.approvalSuccess = response.message;
        this.pending = this.pending.filter((r) => r.id !== id);
        this.actionId = null;
        this.actionType = null;
      },
      error: (err: HttpErrorResponse) => {
        this.approvalError = getApiErrorMessage(err, 'Odbijanje nije uspelo');
        this.actionId = null;
        this.actionType = null;
      }
    });
  }

  isApproving(id: number): boolean {
    return this.actionId === id && this.actionType === 'approve';
  }

  isRejecting(id: number): boolean {
    return this.actionId === id && this.actionType === 'reject';
  }

  isRowBusy(id: number): boolean {
    return this.actionId === id;
  }

  blockUser(): void {
    if (this.blockForm.invalid || this.blocking) {
      this.blockForm.markAllAsTouched();
      return;
    }

    const { userId, reason } = this.blockForm.getRawValue();
    this.blocking = true;
    this.blockError = '';
    this.blockSuccess = '';

    this.adminService.blockUser(Number(userId), { reason }).subscribe({
      next: (response) => {
        this.blockSuccess = response.message;
        this.blockForm.reset();
        this.blocking = false;
      },
      error: (err: HttpErrorResponse) => {
        this.blockError = getApiErrorMessage(err, 'Blokiranje nije uspelo');
        this.blocking = false;
      }
    });
  }
}
