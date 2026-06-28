import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { filter, Subscription } from 'rxjs';
import { ConversationService } from '../../../core/services/conversation.service';
import { AuthService } from '../../../core/services/auth.service';
import { RealtimeService } from '../../../core/services/realtime.service';
import { ConversationListItem } from '../../../core/models/conversation.model';
import { getConversationTitle, getGroupInitials } from '../../../core/utils/conversation.utils';
import { messagePreviewText } from '../../../core/utils/message.utils';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';
import { UserSearchComponent } from '../user-search/user-search.component';
import { CreateGroupComponent } from '../create-group/create-group.component';
import { UserSummary } from '../../../core/models/conversation.model';
import { ProfilePictureComponent } from '../../../shared/profile-picture/profile-picture.component';
import { GroupPictureComponent } from '../../../shared/group-picture/group-picture.component';

@Component({
  selector: 'app-conversation-list',
  standalone: true,
  imports: [
    RouterLink,
    RouterLinkActive,
    DatePipe,
    UserSearchComponent,
    CreateGroupComponent,
    ProfilePictureComponent,
    GroupPictureComponent
  ],
  templateUrl: './conversation-list.component.html',
  styleUrl: './conversation-list.component.css'
})
export class ConversationListComponent implements OnInit, OnDestroy {
  private readonly conversationService = inject(ConversationService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly realtime = inject(RealtimeService);

  private routerSub?: Subscription;

  conversations: ConversationListItem[] = [];
  loading = false;
  errorMessage = '';
  showSearch = false;
  showCreateGroup = false;

  get currentUserId(): number {
    return this.auth.getUser()?.id ?? 0;
  }

  ngOnInit(): void {
    this.loadConversations();
    this.realtime.subscribeToUserConversations((event) => {
      if (event.eventType === 'CONVERSATION_UPDATED') {
        this.loadConversations(true);
      }
    });

    this.routerSub = this.router.events
      .pipe(filter((event) => event instanceof NavigationEnd))
      .subscribe(() => this.loadConversations(true));
  }

  ngOnDestroy(): void {
    this.routerSub?.unsubscribe();
    this.realtime.unsubscribeFromUserConversations();
  }

  loadConversations(silent = false): void {
    if (!silent) {
      this.loading = true;
      this.errorMessage = '';
    }

    this.conversationService.listConversations().subscribe({
      next: (conversations) => {
        this.conversations = conversations;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        if (!silent) {
          this.errorMessage = getApiErrorMessage(err, 'Učitavanje razgovora nije uspelo');
        }
        this.loading = false;
      }
    });
  }

  title(conversation: ConversationListItem): string {
    return getConversationTitle(conversation, this.currentUserId);
  }

  avatarUrl(conversation: ConversationListItem): string | null {
    if (conversation.type === 'GROUP') {
      return conversation.group?.picture ?? null;
    }

    const other = this.otherParticipant(conversation);
    return other?.profilePicture ?? null;
  }

  avatarInitials(conversation: ConversationListItem): string {
    if (conversation.type === 'GROUP' && conversation.group) {
      return getGroupInitials(conversation.group.name);
    }

    const other = this.otherParticipant(conversation);
    if (!other) {
      return '?';
    }

    const first = other.firstName.charAt(0) || '';
    const last = other.lastName.charAt(0) || '';
    return (first + last).toUpperCase() || other.username.charAt(0).toUpperCase();
  }

  private otherParticipant(conversation: ConversationListItem): UserSummary | undefined {
    return conversation.participants.find((p) => p.id !== this.currentUserId);
  }

  onConversationStarted(conversationId: number): void {
    this.showSearch = false;
    this.showCreateGroup = false;
    this.loadConversations(true);
    this.router.navigate(['/chat', conversationId]);
  }

  toggleSearch(): void {
    this.showSearch = !this.showSearch;
    if (this.showSearch) {
      this.showCreateGroup = false;
    }
  }

  toggleCreateGroup(): void {
    this.showCreateGroup = !this.showCreateGroup;
    if (this.showCreateGroup) {
      this.showSearch = false;
    }
  }

  isGroupConversation(conversation: ConversationListItem): boolean {
    return conversation.type === 'GROUP';
  }

  lastMessagePreview(conversation: ConversationListItem): string {
    if (!conversation.lastMessage) {
      return 'Nema poruka';
    }

    return messagePreviewText(
      conversation.lastMessage.content,
      conversation.lastMessage.type
    );
  }
}
