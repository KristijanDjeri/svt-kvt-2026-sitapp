import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewChecked,
  Component,
  ElementRef,
  inject,
  OnDestroy,
  OnInit,
  ViewChild
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { ConversationService } from '../../../core/services/conversation.service';
import { MessageService } from '../../../core/services/message.service';
import { Message, DeliveryStatus, MessagePreview } from '../../../core/models/message.model';
import { ConversationListItem } from '../../../core/models/conversation.model';
import { getConversationTitle } from '../../../core/utils/conversation.utils';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';

@Component({
  selector: 'app-conversation-detail',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './conversation-detail.component.html',
  styleUrl: './conversation-detail.component.css'
})
export class ConversationDetailComponent implements OnInit, OnDestroy, AfterViewChecked {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly messageService = inject(MessageService);
  private readonly conversationService = inject(ConversationService);

  @ViewChild('messagesContainer') messagesContainer?: ElementRef<HTMLDivElement>;

  private routeSub?: Subscription;
  private pollIntervalId?: ReturnType<typeof setInterval>;
  private shouldScroll = false;
  private readonly statusUpdateInFlight = new Set<number>();
  private readonly processedIncomingIds = new Set<number>();

  private readonly pollIntervalMs = 3000;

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

  form = this.fb.nonNullable.group({
    content: ['', [Validators.required, Validators.maxLength(4000)]]
  });

  get currentUserId(): number {
    return this.auth.getUser()?.id ?? 0;
  }

  ngOnInit(): void {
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
      this.stopPolling();
      this.loadTitle();
      this.loadMessages();
    });
  }

  ngOnDestroy(): void {
    this.routeSub?.unsubscribe();
    this.stopPolling();
  }

  ngAfterViewChecked(): void {
    if (this.shouldScroll) {
      this.scrollToBottom();
      this.shouldScroll = false;
    }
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

  loadMessages(): void {
    this.loading = true;
    this.errorMessage = '';

    this.messageService.getMessages(this.conversationId).subscribe({
      next: (messages) => {
        this.messages = messages;
        this.loading = false;
        this.shouldScroll = true;
        this.acknowledgeIncomingMessages(messages);
        this.startPolling();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje poruka nije uspelo');
        this.loading = false;
      }
    });
  }

  private startPolling(): void {
    this.stopPolling();
    this.pollIntervalId = setInterval(() => this.pollMessages(), this.pollIntervalMs);
  }

  private stopPolling(): void {
    if (this.pollIntervalId !== undefined) {
      clearInterval(this.pollIntervalId);
      this.pollIntervalId = undefined;
    }
  }

  private pollMessages(): void {
    if (!this.conversationId || this.loading) {
      return;
    }

    const afterId = this.lastMessageId;
    const request$ =
      afterId !== undefined
        ? this.messageService.getMessages(this.conversationId, afterId)
        : this.messageService.getMessages(this.conversationId);

    request$.subscribe({
      next: (newMessages) => {
        if (newMessages.length > 0) {
          const hadMessages = this.messages.length > 0;
          const incomingFromOther = newMessages.some((m) => !this.isMine(m));

          if (!hadMessages) {
            this.messages = newMessages;
          } else {
            this.messages = [...this.messages, ...newMessages];
          }

          if (incomingFromOther) {
            this.shouldScroll = true;
          }

          this.acknowledgeIncomingMessages(newMessages);
        }

        this.refreshDeliveryStatuses();
      }
    });
  }

  private get lastMessageId(): number | undefined {
    if (this.messages.length === 0) {
      return undefined;
    }

    return this.messages[this.messages.length - 1].id;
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
        this.messages = [...this.messages, message];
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

  confirmForward(targetConversationId: number): void {
    if (!this.forwardingMessage || this.forwardSending) {
      return;
    }

    this.forwardSending = true;
    this.errorMessage = '';

    this.messageService
      .sendMessage(targetConversationId, {
        content: this.forwardingMessage.content,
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

  replyPreviewText(content: string, maxLength = 80): string {
    const trimmed = content.trim();
    if (trimmed.length <= maxLength) {
      return trimmed;
    }

    return `${trimmed.slice(0, maxLength)}…`;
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

  private refreshDeliveryStatuses(): void {
    if (!this.messages.some((message) => this.isMine(message))) {
      return;
    }

    this.messageService.getMessages(this.conversationId).subscribe({
      next: (allMessages) => {
        const statusById = new Map<number, DeliveryStatus | null>();
        for (const message of allMessages) {
          if (this.isMine(message)) {
            statusById.set(message.id, message.deliveryStatus);
          }
        }

        this.messages = this.messages.map((message) =>
          statusById.has(message.id)
            ? { ...message, deliveryStatus: statusById.get(message.id) ?? message.deliveryStatus }
            : message
        );
      }
    });
  }

  private scrollToBottom(): void {
    const el = this.messagesContainer?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
