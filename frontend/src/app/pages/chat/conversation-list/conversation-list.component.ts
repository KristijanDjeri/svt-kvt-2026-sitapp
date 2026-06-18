import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { ConversationService } from '../../../core/services/conversation.service';
import { AuthService } from '../../../core/services/auth.service';
import { ConversationListItem } from '../../../core/models/conversation.model';
import { getConversationTitle } from '../../../core/utils/conversation.utils';
import { ApiErrorResponse } from '../../../core/models/api-error.model';
import { UserSearchComponent } from '../user-search/user-search.component';

@Component({
  selector: 'app-conversation-list',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, DatePipe, UserSearchComponent],
  templateUrl: './conversation-list.component.html',
  styleUrl: './conversation-list.component.css'
})
export class ConversationListComponent implements OnInit {
  private readonly conversationService = inject(ConversationService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  conversations: ConversationListItem[] = [];
  loading = false;
  errorMessage = '';
  showSearch = false;

  get currentUserId(): number {
    return this.auth.getUser()?.id ?? 0;
  }

  ngOnInit(): void {
    this.loadConversations();
  }

  loadConversations(): void {
    this.loading = true;
    this.errorMessage = '';

    this.conversationService.listConversations().subscribe({
      next: (conversations) => {
        this.conversations = conversations;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Učitavanje razgovora nije uspelo';
        this.loading = false;
      }
    });
  }

  title(conversation: ConversationListItem): string {
    return getConversationTitle(conversation, this.currentUserId);
  }

  onConversationStarted(conversationId: number): void {
    this.showSearch = false;
    this.loadConversations();
    this.router.navigate(['/chat', conversationId]);
  }
}
