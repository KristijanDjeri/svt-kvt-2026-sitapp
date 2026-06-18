import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-conversation-detail',
  standalone: true,
  template: '<div class="placeholder">Razgovor #{{ conversationId }} — poruke u sledećem koraku</div>',
  styles: ['.placeholder { display: flex; align-items: center; justify-content: center; height: 100%; color: #667; }']
})
export class ConversationDetailComponent {
  private readonly route = inject(ActivatedRoute);
  conversationId = this.route.snapshot.paramMap.get('conversationId');
}
