import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Client, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { RealtimeEvent } from '../models/realtime.model';
import { Message } from '../models/message.model';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly auth = inject(AuthService);

  private client: Client | null = null;
  private connectPromise: Promise<void> | null = null;
  private readonly conversationSubscriptions = new Map<number, StompSubscription>();
  private readonly userConversationSubscriptions = new Map<number, StompSubscription>();
  private userConversationsSubscription: StompSubscription | null = null;

  subscribeToConversation(
    conversationId: number,
    handler: (event: RealtimeEvent) => void
  ): void {
    void this.ensureConnected().then(() => {
      this.unsubscribeFromConversation(conversationId);

      const subscription = this.client!.subscribe(
        `/topic/conversation/${conversationId}`,
        (frame) => {
          handler(JSON.parse(frame.body) as RealtimeEvent);
        }
      );

      this.conversationSubscriptions.set(conversationId, subscription);

      const userId = this.auth.getUser()?.id;
      if (!userId) {
        return;
      }

      const userSubscription = this.client!.subscribe(
        `/topic/user/${userId}/conversation/${conversationId}`,
        (frame) => {
          handler(JSON.parse(frame.body) as RealtimeEvent);
        }
      );

      this.userConversationSubscriptions.set(conversationId, userSubscription);
    });
  }

  subscribeToUserConversations(handler: (event: RealtimeEvent) => void): void {
    const userId = this.auth.getUser()?.id;
    if (!userId) {
      return;
    }

    void this.ensureConnected().then(() => {
      this.userConversationsSubscription?.unsubscribe();

      this.userConversationsSubscription = this.client!.subscribe(
        `/topic/user/${userId}/conversations`,
        (frame) => {
          handler(JSON.parse(frame.body) as RealtimeEvent);
        }
      );
    });
  }

  unsubscribeFromUserConversations(): void {
    this.userConversationsSubscription?.unsubscribe();
    this.userConversationsSubscription = null;
  }

  unsubscribeFromConversation(conversationId: number): void {
    const subscription = this.conversationSubscriptions.get(conversationId);
    subscription?.unsubscribe();
    this.conversationSubscriptions.delete(conversationId);

    const userSubscription = this.userConversationSubscriptions.get(conversationId);
    userSubscription?.unsubscribe();
    this.userConversationSubscriptions.delete(conversationId);
  }

  disconnect(): void {
    for (const subscription of this.conversationSubscriptions.values()) {
      subscription.unsubscribe();
    }
    this.conversationSubscriptions.clear();
    for (const subscription of this.userConversationSubscriptions.values()) {
      subscription.unsubscribe();
    }
    this.userConversationSubscriptions.clear();
    this.unsubscribeFromUserConversations();
    this.connectPromise = null;
    void this.client?.deactivate();
    this.client = null;
  }

  private ensureConnected(): Promise<void> {
    const token = this.auth.getToken();
    if (!token) {
      return Promise.reject(new Error('Missing auth token'));
    }

    if (this.client?.connected) {
      return Promise.resolve();
    }

    if (!this.connectPromise) {
      this.connectPromise = new Promise((resolve, reject) => {
        this.client = new Client({
          webSocketFactory: () => new SockJS(`${environment.apiUrl}/ws`),
          connectHeaders: {
            Authorization: `Bearer ${token}`
          },
          reconnectDelay: 5000,
          onConnect: () => resolve(),
          onStompError: (frame) => {
            this.connectPromise = null;
            reject(frame.headers['message'] ?? 'WebSocket connection failed');
          },
          onWebSocketClose: () => {
            this.connectPromise = null;
          }
        });

        this.client.activate();
      });
    }

    return this.connectPromise;
  }
}

// Keep Message import used for typing in RealtimeEvent consumers
export type { Message };