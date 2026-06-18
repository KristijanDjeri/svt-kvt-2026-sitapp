import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConversationListComponent } from './conversation-list/conversation-list.component';

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [RouterOutlet, ConversationListComponent],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.css'
})
export class ChatComponent {}
