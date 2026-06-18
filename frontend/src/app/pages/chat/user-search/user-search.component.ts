import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConversationService } from '../../../core/services/conversation.service';
import { UserService } from '../../../core/services/user.service';
import { UserSummary } from '../../../core/models/conversation.model';
import { ApiErrorResponse } from '../../../core/models/api-error.model';

@Component({
  selector: 'app-user-search',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './user-search.component.html',
  styleUrl: './user-search.component.css'
})
export class UserSearchComponent {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly conversationService = inject(ConversationService);

  conversationStarted = output<number>();

  results: UserSummary[] = [];
  searching = false;
  hasSearched = false;
  startingId: number | null = null;
  errorMessage = '';

  form = this.fb.nonNullable.group({
    q: ['', Validators.required]
  });

  search(): void {
    if (this.form.invalid || this.searching) {
      this.form.markAllAsTouched();
      return;
    }

    const q = this.form.controls.q.value.trim();
    if (!q) {
      return;
    }

    this.searching = true;
    this.errorMessage = '';
    this.results = [];
    this.hasSearched = false;

    this.userService.searchUsers(q).subscribe({
      next: (users) => {
        this.results = users;
        this.hasSearched = true;
        this.searching = false;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Pretraga nije uspela';
        this.searching = false;
      }
    });
  }

  startConversation(user: UserSummary): void {
    if (this.startingId !== null) {
      return;
    }

    this.startingId = user.id;
    this.errorMessage = '';

    this.conversationService.startConversation(user.id).subscribe({
      next: (conversation) => {
        this.conversationStarted.emit(conversation.id);
        this.startingId = null;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Pokretanje razgovora nije uspelo';
        this.startingId = null;
      }
    });
  }
}
