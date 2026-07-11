import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewChecked,
  Component,
  ElementRef,
  inject,
  NgZone,
  OnDestroy,
  OnInit,
  ViewChild
} from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject, Subscription, debounceTime, distinctUntilChanged, switchMap } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { ConversationService } from '../../../core/services/conversation.service';
import { GroupService } from '../../../core/services/group.service';
import { MessageService } from '../../../core/services/message.service';
import { RealtimeService } from '../../../core/services/realtime.service';
import { StarredMessageService } from '../../../core/services/starred-message.service';
import { Message, DeliveryStatus, MessagePreview } from '../../../core/models/message.model';
import { RealtimeEvent } from '../../../core/models/realtime.model';
import { ConversationListItem } from '../../../core/models/conversation.model';
import { UserPublicProfile } from '../../../core/models/user-public-profile.model';
import { getConversationTitle } from '../../../core/utils/conversation.utils';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';
import { GroupMembersPanelComponent } from '../group-members-panel/group-members-panel.component';
import { GroupEditPanelComponent } from '../group-edit-panel/group-edit-panel.component';
import { VoiceMessagePlayerComponent } from '../../../shared/voice-message-player/voice-message-player.component';
import { ProfilePictureComponent } from '../../../shared/profile-picture/profile-picture.component';
import { UserService } from '../../../core/services/user.service';
import { messagePreviewText } from '../../../core/utils/message.utils';

@Component({
  selector: 'app-conversation-detail',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    FormsModule,
    DatePipe,
    GroupMembersPanelComponent,
    GroupEditPanelComponent,
    VoiceMessagePlayerComponent,
    ProfilePictureComponent
  ],
  templateUrl: './conversation-detail.component.html',
  styleUrl: './conversation-detail.component.css'
})
export class ConversationDetailComponent implements OnInit, OnDestroy, AfterViewChecked {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly messageService = inject(MessageService);
  private readonly starredMessageService = inject(StarredMessageService);
  private readonly conversationService = inject(ConversationService);
  private readonly groupService = inject(GroupService);
  private readonly realtime = inject(RealtimeService);
  private readonly userService = inject(UserService);
  private readonly ngZone = inject(NgZone);

  @ViewChild('messagesContainer') messagesContainer?: ElementRef<HTMLDivElement>;

  private routeSub?: Subscription;
  private searchSub?: Subscription;
  private readonly searchInput$ = new Subject<string>();
  private shouldScroll = false;
  private readonly statusUpdateInFlight = new Set<number>();
  private readonly processedIncomingIds = new Set<number>();
  private mediaRecorder: MediaRecorder | null = null;
  private mediaStream: MediaStream | null = null;
  private recordedChunks: Blob[] = [];
  private recordingTimerId?: ReturnType<typeof setInterval>;
  private sendAfterStop = false;

  readonly quickReactions = ['👍', '❤', '😂'] as const;

  conversationId = 0;
  title = 'Razgovor';
  messages: Message[] = [];
  loading = false;
  sending = false;
  errorMessage = '';
  replyingTo: Message | null = null;
  forwardingMessage: Message | null = null;
  forwardTargets: ConversationListItem[] = [];
  forwardTargetsLoading = false;
  forwardSending = false;
  reactionPickerMessageId: number | null = null;
  showMessageSearch = false;
  messageSearchInput = '';
  activeSearchQuery = '';
  isSearchMode = false;
  searchLoading = false;
  isGroupAdmin = false;
  isGroupMember = false;
  groupId: number | null = null;
  showGroupMembersPanel = false;
  leaveInFlight = false;
  showGroupEditPanel = false;
  isRecording = false;
  recordingSeconds = 0;
  voiceSending = false;
  recordedBlob: Blob | null = null;
  recordedDurationSeconds = 0;
  viewedProfile: UserPublicProfile | null = null;
  profilePreviewLoading = false;
  profilePreviewError = '';

  readonly reactionUpdating = new Set<number>();
  readonly starUpdating = new Set<number>();
  readonly deleteUpdating = new Set<number>();

  form = this.fb.nonNullable.group({
    content: ['', [Validators.required, Validators.maxLength(4000)]]
  });

  get currentUserId(): number {
    return this.auth.getUser()?.id ?? 0;
  }

  ngOnInit(): void {
    this.setupMessageSearch();

    this.routeSub = this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('conversationId'));
      if (!id) {
        return;
      }

      this.conversationId = id;
      this.messages = [];
      this.errorMessage = '';
      this.form.reset();
      this.processedIncomingIds.clear();
      this.statusUpdateInFlight.clear();
      this.replyingTo = null;
      this.forwardingMessage = null;
      this.forwardTargets = [];
      this.reactionPickerMessageId = null;
      this.clearMessageSearch(false);
      this.unsubscribeRealtime();
      this.isGroupAdmin = false;
      this.isGroupMember = false;
      this.groupId = null;
      this.showGroupMembersPanel = false;
      this.showGroupEditPanel = false;
      this.leaveInFlight = false;
      this.cancelVoiceRecording();
      this.loadTitle();
      this.loadGroupAdminStatus();
      this.loadMessages();
    });
  }

  ngOnDestroy(): void {
    this.routeSub?.unsubscribe();
    this.searchSub?.unsubscribe();
    this.cancelVoiceRecording();
    this.unsubscribeRealtime();
  }

  ngAfterViewChecked(): void {
    if (this.shouldScroll) {
      this.scrollToBottom();
      this.shouldScroll = false;
    }
  }

  private setupMessageSearch(): void {
    this.searchSub = this.searchInput$
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        switchMap((query) => {
          const trimmed = query.trim();
          if (!trimmed) {
            this.isSearchMode = false;
            this.activeSearchQuery = '';
            this.searchLoading = true;
            return this.messageService.getMessages(this.conversationId);
          }

          this.isSearchMode = true;
          this.activeSearchQuery = trimmed;
          this.searchLoading = true;
          this.unsubscribeRealtime();
          return this.messageService.searchMessages(this.conversationId, trimmed);
        })
      )
      .subscribe({
        next: (messages) => {
          this.messages = messages.map((message) => this.normalizeMessage(message));
          this.searchLoading = false;

          if (!this.isSearchMode) {
            this.subscribeRealtime();
          }
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage = getApiErrorMessage(err, 'Pretraga poruka nije uspela');
          this.searchLoading = false;
        }
      });
  }

  loadTitle(): void {
    this.conversationService.listConversations().subscribe({
      next: (conversations) => {
        const conversation = conversations.find((c) => c.id === this.conversationId);
        if (conversation) {
          this.title = getConversationTitle(conversation, this.currentUserId);
        }
      }
    });
  }

  loadGroupAdminStatus(): void {
    this.groupService.getGroupByConversation(this.conversationId).subscribe({
      next: (group) => {
        this.groupId = group.id;
        this.isGroupMember = group.members.some((member) => member.user.id === this.currentUserId);
        this.isGroupAdmin =
          group.members.find((member) => member.user.id === this.currentUserId)?.role === 'ADMIN';
      },
      error: () => {
        this.groupId = null;
        this.isGroupMember = false;
        this.isGroupAdmin = false;
      }
    });
  }

  leaveGroup(): void {
    if (!this.groupId || !this.isGroupMember || this.leaveInFlight) {
      return;
    }

    this.leaveInFlight = true;
    this.errorMessage = '';

    this.groupService.removeMember(this.groupId, this.currentUserId).subscribe({
      next: () => {
        this.leaveInFlight = false;
        this.onLeftGroup();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Napuštanje grupe nije uspelo');
        this.leaveInFlight = false;
      }
    });
  }

  onLeftGroup(): void {
    this.showGroupMembersPanel = false;
    this.unsubscribeRealtime();
    void this.router.navigate(['/chat']);
  }

  openGroupMembersPanel(): void {
    this.showGroupMembersPanel = true;
  }

  closeGroupMembersPanel(): void {
    this.showGroupMembersPanel = false;
    this.loadGroupAdminStatus();
  }

  openGroupEditPanel(): void {
    this.showGroupEditPanel = true;
  }

  closeGroupEditPanel(): void {
    this.showGroupEditPanel = false;
  }

  onGroupUpdated(): void {
    this.loadTitle();
    this.loadMessages();
  }

  loadMessages(): void {
    this.loading = true;
    this.errorMessage = '';

    this.messageService.getMessages(this.conversationId).subscribe({
      next: (messages) => {
        this.messages = messages.map((message) => this.normalizeMessage(message));
        this.loading = false;
        this.shouldScroll = true;
        this.acknowledgeIncomingMessages(messages);
        this.subscribeRealtime();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje poruka nije uspelo');
        this.loading = false;
      }
    });
  }

  private subscribeRealtime(): void {
    if (!this.conversationId || this.isSearchMode) {
      return;
    }

    this.realtime.subscribeToConversation(this.conversationId, (event) => {
      this.handleRealtimeEvent(event);
    });
  }

  private handleRealtimeEvent(event: RealtimeEvent): void {
    if (this.isSearchMode) {
      return;
    }

    if (event.eventType === 'MESSAGE_DELETED' && event.messageId) {
      this.messages = this.messages.filter((message) => message.id !== event.messageId);
      return;
    }

    if (event.eventType !== 'MESSAGE' || !event.message) {
      return;
    }

    this.handleRealtimeMessage(event.message);
  }

  private unsubscribeRealtime(): void {
    if (this.conversationId) {
      this.realtime.unsubscribeFromConversation(this.conversationId);
    }
  }

  private handleRealtimeMessage(message: Message): void {
    if (this.isSearchMode) {
      return;
    }

    const wasNew = this.upsertMessage(message);

    if (wasNew && !this.isMine(message)) {
      this.shouldScroll = true;
      this.acknowledgeIncomingMessages([this.normalizeMessage(message)]);
    }
  }

  /** Insert or merge by id. Returns true when the message was newly added. */
  private upsertMessage(message: Message): boolean {
    const normalized = this.normalizeMessage(message);
    const existingIndex = this.messages.findIndex((item) => item.id === normalized.id);

    if (existingIndex === -1) {
      this.messages = [...this.messages, normalized];
      return true;
    }

    const existing = this.messages[existingIndex];
    this.messages = this.messages.map((item) =>
      item.id === normalized.id ? this.mergeRealtimeMessage(existing, normalized) : item
    );
    return false;
  }

  private mergeRealtimeMessage(existing: Message, incoming: Message): Message {
    return {
      ...incoming,
      deliveryStatus: this.isMine(incoming)
        ? incoming.deliveryStatus ?? existing.deliveryStatus
        : existing.deliveryStatus,
      reactions: incoming.reactions.map((reaction) => ({
        ...reaction,
        reactedByCurrentUser:
          existing.reactions.find((item) => item.emoji === reaction.emoji)?.reactedByCurrentUser ??
          reaction.reactedByCurrentUser
      })),
      starred: existing.starred
    };
  }

  send(): void {
    if (this.form.invalid || this.sending) {
      this.form.markAllAsTouched();
      return;
    }

    const content = this.form.controls.content.value.trim();
    if (!content) {
      return;
    }

    this.sending = true;
    this.errorMessage = '';

    const request: { content: string; replyToId?: number } = { content };
    if (this.replyingTo) {
      request.replyToId = this.replyingTo.id;
    }

    this.messageService.sendMessage(this.conversationId, request).subscribe({
      next: (message) => {
        this.upsertMessage(message);
        this.form.reset();
        this.replyingTo = null;
        this.sending = false;
        this.shouldScroll = true;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Slanje poruke nije uspelo');
        this.sending = false;
      }
    });
  }

  async toggleVoiceRecording(): Promise<void> {
    if (this.isRecording || this.voiceSending) {
      return;
    }

    await this.startVoiceRecording();
  }

  /** Stops recording (if needed) and sends the voice message immediately. */
  sendVoiceMessage(): void {
    if (this.voiceSending) {
      return;
    }

    if (this.isRecording) {
      this.sendAfterStop = true;
      this.voiceSending = true;
      this.errorMessage = '';
      this.stopVoiceRecording();
      return;
    }

    this.uploadRecordedVoice();
  }

  cancelVoiceRecording(): void {
    this.sendAfterStop = false;
    this.voiceSending = false;
    this.clearRecordingTimer();
    this.isRecording = false;
    this.clearRecordedVoice();

    if (this.mediaRecorder && this.mediaRecorder.state !== 'inactive') {
      this.mediaRecorder.onstop = null;
      this.mediaRecorder.stop();
    }

    this.cleanupRecordingResources();
  }

  formatRecordingDuration(totalSeconds: number): string {
    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  }

  isSystemMessage(message: Message): boolean {
    return message.type === 'SYSTEM';
  }

  private async startVoiceRecording(): Promise<void> {
    if (!navigator.mediaDevices?.getUserMedia) {
      this.errorMessage = 'Mikrofon nije podržan u ovom pregledaču';
      return;
    }

    try {
      this.errorMessage = '';
      this.sendAfterStop = false;
      this.clearRecordedVoice();
      this.recordedChunks = [];

      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      this.mediaStream = stream;

      const mimeType = MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
        ? 'audio/webm;codecs=opus'
        : 'audio/webm';

      const recorder = new MediaRecorder(stream, { mimeType });
      this.mediaRecorder = recorder;

      recorder.ondataavailable = (event) => {
        if (event.data.size > 0) {
          this.recordedChunks.push(event.data);
        }
      };

      recorder.onstop = () => {
        // MediaRecorder events often fire outside Angular's zone.
        this.ngZone.run(() => {
          const durationSeconds = this.recordingSeconds;
          if (this.recordedChunks.length > 0) {
            // Use base MIME type — audio service rejects parameters like codecs=opus.
            this.recordedBlob = new Blob(this.recordedChunks, { type: 'audio/webm' });
            this.recordedDurationSeconds = durationSeconds;
          }
          this.cleanupRecordingStream();

          if (this.sendAfterStop) {
            this.sendAfterStop = false;
            this.uploadRecordedVoice();
          }
        });
      };

      // timeslice keeps chunks flowing so stop produces data promptly
      recorder.start(250);
      this.isRecording = true;
      this.recordingSeconds = 0;
      this.recordingTimerId = setInterval(() => {
        this.recordingSeconds += 1;
        if (this.recordingSeconds >= 300) {
          this.sendVoiceMessage();
        }
      }, 1000);
    } catch {
      this.errorMessage = 'Pristup mikrofonu nije dozvoljen';
      this.cleanupRecordingResources();
    }
  }

  private stopVoiceRecording(): void {
    if (!this.isRecording || !this.mediaRecorder) {
      return;
    }

    this.clearRecordingTimer();
    this.isRecording = false;

    if (this.mediaRecorder.state !== 'inactive') {
      this.mediaRecorder.stop();
    }
  }

  private uploadRecordedVoice(): void {
    if (!this.recordedBlob) {
      this.voiceSending = false;
      this.errorMessage = 'Snimanje glasa nije uspelo';
      return;
    }

    const duration = Math.max(1, this.recordedDurationSeconds || this.recordingSeconds);
    this.voiceSending = true;
    this.errorMessage = '';

    const replyToId = this.replyingTo?.id;
    this.messageService
      .sendVoiceMessage(this.conversationId, this.recordedBlob, duration, replyToId)
      .subscribe({
        next: (message) => {
          this.upsertMessage(message);
          this.clearRecordedVoice();
          this.replyingTo = null;
          this.voiceSending = false;
          this.shouldScroll = true;
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage = getApiErrorMessage(err, 'Slanje glasovne poruke nije uspelo');
          this.voiceSending = false;
          this.clearRecordedVoice();
        }
      });
  }

  private clearRecordedVoice(): void {
    this.recordedBlob = null;
    this.recordedChunks = [];
    this.recordingSeconds = 0;
    this.recordedDurationSeconds = 0;
  }

  private clearRecordingTimer(): void {
    if (this.recordingTimerId) {
      clearInterval(this.recordingTimerId);
      this.recordingTimerId = undefined;
    }
  }

  private cleanupRecordingStream(): void {
    this.mediaStream?.getTracks().forEach((track) => track.stop());
    this.mediaStream = null;
    this.mediaRecorder = null;
  }

  private cleanupRecordingResources(): void {
    this.clearRecordingTimer();
    this.cleanupRecordingStream();
  }

  isMine(message: Message): boolean {
    return message.sender.id === this.currentUserId;
  }

  startReply(message: Message): void {
    this.replyingTo = message;
  }

  cancelReply(): void {
    this.replyingTo = null;
  }

  startForward(message: Message): void {
    this.forwardingMessage = message;
    this.forwardTargetsLoading = true;
    this.forwardTargets = [];

    this.conversationService.listConversations().subscribe({
      next: (conversations) => {
        this.forwardTargets = conversations.filter((c) => c.id !== this.conversationId);
        this.forwardTargetsLoading = false;
      },
      error: () => {
        this.errorMessage = 'Učitavanje razgovora za prosleđivanje nije uspelo';
        this.forwardTargetsLoading = false;
        this.forwardingMessage = null;
      }
    });
  }

  cancelForward(): void {
    this.forwardingMessage = null;
    this.forwardTargets = [];
    this.forwardSending = false;
  }

  openUserProfilePreview(userId: number, event?: Event): void {
    event?.stopPropagation();
    this.viewedProfile = null;
    this.profilePreviewError = '';
    this.profilePreviewLoading = true;

    this.userService.getPublicProfile(userId).subscribe({
      next: (profile) => {
        this.viewedProfile = profile;
        this.profilePreviewLoading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.profilePreviewError = getApiErrorMessage(err, 'Učitavanje profila nije uspelo');
        this.profilePreviewLoading = false;
      }
    });
  }

  closeUserProfilePreview(): void {
    this.viewedProfile = null;
    this.profilePreviewLoading = false;
    this.profilePreviewError = '';
  }

  profilePreviewInitials(): string {
    if (!this.viewedProfile) {
      return '?';
    }

    const first = this.viewedProfile.firstName.charAt(0) || '';
    const last = this.viewedProfile.lastName.charAt(0) || '';
    return (first + last).toUpperCase() || this.viewedProfile.username.charAt(0).toUpperCase();
  }

  isProfilePreviewOpen(): boolean {
    return this.profilePreviewLoading || !!this.viewedProfile || !!this.profilePreviewError;
  }

  confirmForward(targetConversationId: number): void {
    if (!this.forwardingMessage || this.forwardSending) {
      return;
    }

    this.forwardSending = true;
    this.errorMessage = '';

    this.messageService
      .sendMessage(targetConversationId, {
        content: messagePreviewText(this.forwardingMessage.content, this.forwardingMessage.type),
        forwardedFromId: this.forwardingMessage.id
      })
      .subscribe({
        next: () => {
          this.cancelForward();
          this.router.navigate(['/chat', targetConversationId]);
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage = getApiErrorMessage(err, 'Prosleđivanje poruke nije uspelo');
          this.forwardSending = false;
        }
      });
  }

  conversationTitle(conversation: ConversationListItem): string {
    return getConversationTitle(conversation, this.currentUserId);
  }

  replyAuthorName(source: Message | MessagePreview): string {
    return `${source.sender.firstName} ${source.sender.lastName}`;
  }

  replyPreviewText(content: string, type: string = 'TEXT', maxLength = 80): string {
    return messagePreviewText(content, type, maxLength);
  }

  toggleMessageSearch(): void {
    this.showMessageSearch = !this.showMessageSearch;
    if (!this.showMessageSearch) {
      this.clearMessageSearch();
    }
  }

  clearMessageSearch(triggerSearch = true): void {
    this.showMessageSearch = false;
    this.messageSearchInput = '';
    this.activeSearchQuery = '';
    this.isSearchMode = false;

    if (triggerSearch) {
      this.searchInput$.next('');
    }
  }

  onMessageSearchInput(): void {
    this.searchInput$.next(this.messageSearchInput);
  }

  contentHighlightParts(content: string): { text: string; highlight: boolean }[] {
    const query = this.activeSearchQuery.trim();
    if (!this.isSearchMode || !query) {
      return [{ text: content, highlight: false }];
    }

    const parts: { text: string; highlight: boolean }[] = [];
    const pattern = new RegExp(this.escapeRegExp(query), 'gi');
    let lastIndex = 0;
    let match: RegExpExecArray | null;

    while ((match = pattern.exec(content)) !== null) {
      if (match.index > lastIndex) {
        parts.push({ text: content.slice(lastIndex, match.index), highlight: false });
      }

      parts.push({ text: match[0], highlight: true });
      lastIndex = match.index + match[0].length;
    }

    if (lastIndex < content.length) {
      parts.push({ text: content.slice(lastIndex), highlight: false });
    }

    return parts.length > 0 ? parts : [{ text: content, highlight: false }];
  }

  toggleReactionPicker(messageId: number): void {
    this.reactionPickerMessageId = this.reactionPickerMessageId === messageId ? null : messageId;
  }

  toggleStar(message: Message): void {
    if (this.starUpdating.has(message.id)) {
      return;
    }

    this.starUpdating.add(message.id);
    this.errorMessage = '';

    const request$ = message.starred
      ? this.starredMessageService.unstarMessage(this.conversationId, message.id)
      : this.starredMessageService.starMessage(this.conversationId, message.id);

    request$.subscribe({
      next: (updated) => {
        this.updateMessageInList(updated);
        this.starUpdating.delete(message.id);
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Ažuriranje sačuvane poruke nije uspelo');
        this.starUpdating.delete(message.id);
      }
    });
  }

  toggleReaction(message: Message, emoji: string): void {
    if (this.reactionUpdating.has(message.id)) {
      return;
    }

    const reacted =
      message.reactions.find((reaction) => reaction.emoji === emoji)?.reactedByCurrentUser ?? false;

    this.reactionUpdating.add(message.id);
    this.errorMessage = '';

    const request$ = reacted
      ? this.messageService.removeReaction(this.conversationId, message.id, emoji)
      : this.messageService.addReaction(this.conversationId, message.id, emoji);

    request$.subscribe({
      next: (updated) => {
        this.updateMessageInList(updated);
        this.reactionUpdating.delete(message.id);
        this.reactionPickerMessageId = null;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Ažuriranje reakcije nije uspelo');
        this.reactionUpdating.delete(message.id);
      }
    });
  }

  deleteMessage(message: Message): void {
    if (!this.isMine(message) || this.isSystemMessage(message) || this.deleteUpdating.has(message.id)) {
      return;
    }

    this.deleteUpdating.add(message.id);
    this.errorMessage = '';

    this.messageService.deleteMessage(this.conversationId, message.id).subscribe({
      next: () => {
        this.messages = this.messages.filter((item) => item.id !== message.id);
        this.deleteUpdating.delete(message.id);
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Brisanje poruke nije uspelo');
        this.deleteUpdating.delete(message.id);
      }
    });
  }

  statusLabel(status: Message['deliveryStatus']): string {
    switch (status) {
      case 'READ':
        return '✓✓';
      case 'DELIVERED':
        return '✓✓';
      case 'SENT':
        return '✓';
      default:
        return '';
    }
  }

  statusClass(status: Message['deliveryStatus']): string {
    switch (status) {
      case 'READ':
        return 'read';
      case 'DELIVERED':
        return 'delivered';
      case 'SENT':
        return 'sent';
      default:
        return '';
    }
  }

  private acknowledgeIncomingMessages(messages: Message[]): void {
    for (const message of messages) {
      if (this.isMine(message) || this.processedIncomingIds.has(message.id)) {
        continue;
      }

      this.processedIncomingIds.add(message.id);
      this.markDeliveredThenRead(message.id);
    }
  }

  private markDeliveredThenRead(messageId: number): void {
    if (this.statusUpdateInFlight.has(messageId)) {
      return;
    }

    this.statusUpdateInFlight.add(messageId);

    this.messageService
      .updateMessageStatus(this.conversationId, messageId, 'DELIVERED')
      .subscribe({
        next: () => this.markRead(messageId),
        error: () => this.markRead(messageId)
      });
  }

  private markRead(messageId: number): void {
    this.messageService
      .updateMessageStatus(this.conversationId, messageId, 'READ')
      .subscribe({
        next: () => this.statusUpdateInFlight.delete(messageId),
        error: () => this.statusUpdateInFlight.delete(messageId)
      });
  }

  private updateMessageInList(updated: Message): void {
    const normalized = this.normalizeMessage(updated);
    this.messages = this.messages.map((message) =>
      message.id === normalized.id ? normalized : message
    );
  }

  private normalizeMessage(message: Message): Message {
    return {
      ...message,
      reactions: message.reactions ?? [],
      starred: message.starred ?? false
    };
  }

  private escapeRegExp(value: string): string {
    return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  }

  private scrollToBottom(): void {
    const el = this.messagesContainer?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
