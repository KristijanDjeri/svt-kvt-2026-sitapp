import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StarredMessageService } from '../../core/services/starred-message.service';
import { StarredMessage } from '../../core/models/starred-message.model';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';

@Component({
  selector: 'app-starred-messages',
  standalone: true,
  imports: [RouterLink, DatePipe],
  templateUrl: './starred-messages.component.html',
  styleUrl: './starred-messages.component.css'
})
export class StarredMessagesComponent implements OnInit {
  private readonly starredMessageService = inject(StarredMessageService);

  messages: StarredMessage[] = [];
  loading = false;
  errorMessage = '';

  ngOnInit(): void {
    this.loadStarredMessages();
  }

  loadStarredMessages(): void {
    this.loading = true;
    this.errorMessage = '';

    this.starredMessageService.listStarredMessages().subscribe({
      next: (messages) => {
        this.messages = messages;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje sačuvanih poruka nije uspelo');
        this.loading = false;
      }
    });
  }

  senderName(message: StarredMessage): string {
    return `${message.sender.firstName} ${message.sender.lastName}`;
  }

  previewText(content: string, maxLength = 120): string {
    const trimmed = content.trim();
    if (trimmed.length <= maxLength) {
      return trimmed;
    }

    return `${trimmed.slice(0, maxLength)}…`;
  }
}
