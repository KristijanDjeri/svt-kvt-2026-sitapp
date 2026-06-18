import { AsyncPipe } from '@angular/common';
import { Component, Input, OnChanges, SimpleChanges, inject } from '@angular/core';
import { Observable, of } from 'rxjs';
import { ProfilePictureService } from '../../core/services/profile-picture.service';

@Component({
  selector: 'app-profile-picture',
  standalone: true,
  imports: [AsyncPipe],
  template: `
    @if (imageUrl$ | async; as imageUrl) {
      <img [src]="imageUrl" [alt]="alt" />
    } @else if (showFallback) {
      <span class="avatar-fallback">{{ initials }}</span>
    }
  `,
  styles: `
    :host {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 100%;
      height: 100%;
    }

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .avatar-fallback {
      font-size: 0.85rem;
      font-weight: 600;
      color: #54656f;
    }
  `
})
export class ProfilePictureComponent implements OnChanges {
  private readonly profilePictureService = inject(ProfilePictureService);

  @Input({ required: true }) filename: string | null = null;
  @Input() alt = '';
  @Input() initials = '?';
  @Input() showFallback = true;

  imageUrl$: Observable<string | null> = of(null);

  ngOnChanges(changes: SimpleChanges): void {
    if ('filename' in changes) {
      this.imageUrl$ = this.filename
        ? this.profilePictureService.getObjectUrl(this.filename)
        : of(null);
    }
  }
}
