import { Injectable, inject } from '@angular/core';
import { Client, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { Message } from '../models/message.model';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly auth = inject(AuthService);

  private client: Client | null = null;
  private connectPromise: Promise<void> | null = null;
  private readonly subscriptions = new Map<number, StompSubscription>();

  subscribeToConversation(
    conversationId: number,
    handler: (message: Message) => void
  ): void {
    void this.ensureConnected().then(() => {
      this.unsubscribeFromConversation(conversationId);

      const subscription = this.client!.subscribe(
        `/topic/conversation/${conversationId}`,
        (frame) => {
          handler(JSON.parse(frame.body) as Message);
        }
      );

      this.subscriptions.set(conversationId, subscription);
    });
  }

  unsubscribeFromConversation(conversationId: number): void {
    const subscription = this.subscriptions.get(conversationId);
    subscription?.unsubscribe();
    this.subscriptions.delete(conversationId);
  }

  disconnect(): void {
    for (const subscription of this.subscriptions.values()) {
      subscription.unsubscribe();
    }
    this.subscriptions.clear();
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
