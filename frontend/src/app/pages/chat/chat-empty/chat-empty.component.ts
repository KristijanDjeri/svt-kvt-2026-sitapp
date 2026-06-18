import { Component } from '@angular/core';

@Component({
  selector: 'app-chat-empty',
  standalone: true,
  template: '<div class="empty">Izaberite razgovor ili pokrenite novi</div>',
  styles: ['.empty { display: flex; align-items: center; justify-content: center; height: 100%; color: #667; }']
})
export class ChatEmptyComponent {}
