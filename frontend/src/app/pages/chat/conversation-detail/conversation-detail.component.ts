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
import { ActivatedRoute } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { ConversationService } from '../../../core/services/conversation.service';
import { MessageService } from '../../../core/services/message.service';
import { Message } from '../../../core/models/message.model';
import { getConversationTitle } from '../../../core/utils/conversation.utils';
import { ApiErrorResponse } from '../../../core/models/api-error.model';

@Component({
  selector: 'app-conversation-detail',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './conversation-detail.component.html',
  styleUrl: './conversation-detail.component.css'
})
export class ConversationDetailComponent implements OnInit, OnDestroy, AfterViewChecked {
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly messageService = inject(MessageService);
  private readonly conversationService = inject(ConversationService);

  @ViewChild('messagesContainer') messagesContainer?: ElementRef<HTMLDivElement>;

  private routeSub?: Subscription;
  private shouldScroll = false;

  conversationId = 0;
  title = 'Razgovor';
  messages: Message[] = [];
  loading = false;
  sending = false;
  errorMessage = '';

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
      this.loadTitle();
      this.loadMessages();
    });
  }

  ngOnDestroy(): void {
    this.routeSub?.unsubscribe();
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
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Učitavanje poruka nije uspelo';
        this.loading = false;
      }
    });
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

    this.messageService.sendMessage(this.conversationId, { content }).subscribe({
      next: (message) => {
        this.messages = [...this.messages, message];
        this.form.reset();
        this.sending = false;
        this.shouldScroll = true;
      },
      error: (err: HttpErrorResponse) => {
        const apiError = err.error as ApiErrorResponse | null;
        this.errorMessage = apiError?.message ?? 'Slanje poruke nije uspelo';
        this.sending = false;
      }
    });
  }

  isMine(message: Message): boolean {
    return message.sender.id === this.currentUserId;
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

  private scrollToBottom(): void {
    const el = this.messagesContainer?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
