import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, distinctUntilChanged, of, Subject, switchMap } from 'rxjs';
import { AdminService } from '../../core/services/admin.service';
import { UserService } from '../../core/services/user.service';
import { PendingRegistration } from '../../core/models/pending-registration.model';
import { UserSummary } from '../../core/models/conversation.model';
import { BlockedUser } from '../../core/models/user-public-profile.model';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';
import { AdminAnalyticsComponent } from './admin-analytics/admin-analytics.component';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, AdminAnalyticsComponent],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly userService = inject(UserService);
  private readonly fb = inject(FormBuilder);
  private readonly userSearch$ = new Subject<string>();

  pending: PendingRegistration[] = [];
  users: UserSummary[] = [];
  blockedUsers: BlockedUser[] = [];
  userSearchResults: UserSummary[] = [];
  showUserSuggestions = false;

  loading = false;
  usersLoading = false;
  blockedLoading = false;
  unblockingId: number | null = null;
  actionId: number | null = null;
  actionType: 'approve' | 'reject' | null = null;
  approvalError = '';
  approvalSuccess = '';

  blocking = false;
  blockError = '';
  blockSuccess = '';
  selectedUserId: number | null = null;

  blockForm = this.fb.nonNullable.group({
    userQuery: ['', Validators.required],
    reason: ['', [Validators.required, Validators.maxLength(500)]]
  });

  ngOnInit(): void {
    this.loadPending();
    this.loadUsers();
    this.loadBlockedUsers();
    this.setupUserSearch();
  }

  private setupUserSearch(): void {
    this.userSearch$
      .pipe(
        debounceTime(250),
        distinctUntilChanged(),
        switchMap((query) => {
          const trimmed = query.trim();
          if (!trimmed) {
            this.userSearchResults = [];
            this.showUserSuggestions = false;
            return of([]);
          }
          return this.userService.searchUsers(trimmed);
        })
      )
      .subscribe({
        next: (users) => {
          this.userSearchResults = users;
          this.showUserSuggestions = users.length > 0;
        }
      });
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

  loadUsers(): void {
    this.usersLoading = true;

    this.adminService.getUsers().subscribe({
      next: (users) => {
        this.users = users;
        this.usersLoading = false;
      },
      error: () => {
        this.usersLoading = false;
      }
    });
  }

  loadBlockedUsers(): void {
    this.blockedLoading = true;

    this.adminService.getBlockedUsers().subscribe({
      next: (users) => {
        this.blockedUsers = users;
        this.blockedLoading = false;
      },
      error: () => {
        this.blockedLoading = false;
      }
    });
  }

  unblockUser(userId: number): void {
    if (this.unblockingId !== null) {
      return;
    }

    this.unblockingId = userId;
    this.blockError = '';
    this.blockSuccess = '';

    this.adminService.unblockUser(userId).subscribe({
      next: (response) => {
        this.blockSuccess = response.message;
        this.unblockingId = null;
        this.loadBlockedUsers();
        this.loadUsers();
      },
      error: (err: HttpErrorResponse) => {
        this.blockError = getApiErrorMessage(err, 'Uklanjanje blokade nije uspelo');
        this.unblockingId = null;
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
        this.loadUsers();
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

  onUserQueryInput(): void {
    const query = this.blockForm.controls.userQuery.value;
    this.selectedUserId = null;
    this.userSearch$.next(query);
  }

  selectUser(user: UserSummary): void {
    this.selectedUserId = user.id;
    this.blockForm.controls.userQuery.setValue(`${user.username} (ID: ${user.id})`);
    this.showUserSuggestions = false;
    this.userSearchResults = [];
  }

  blockUser(): void {
    if (this.blockForm.invalid || this.blocking) {
      this.blockForm.markAllAsTouched();
      return;
    }

    if (this.selectedUserId === null) {
      this.blockError = 'Izaberi korisnika iz pretrage po korisničkom imenu';
      return;
    }

    const { reason } = this.blockForm.getRawValue();
    this.blocking = true;
    this.blockError = '';
    this.blockSuccess = '';

    this.adminService.blockUser(this.selectedUserId, { reason }).subscribe({
      next: (response) => {
        this.blockSuccess = response.message;
        this.blockForm.reset();
        this.selectedUserId = null;
        this.blocking = false;
        this.loadUsers();
        this.loadBlockedUsers();
      },
      error: (err: HttpErrorResponse) => {
        this.blockError = getApiErrorMessage(err, 'Blokiranje nije uspelo');
        this.blocking = false;
      }
    });
  }
}
