import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { GroupInvitePreview } from '../../core/models/group.model';
import { GroupPictureService } from '../../core/services/group-picture.service';
import { GroupService } from '../../core/services/group.service';
import { getApiErrorMessage } from '../../core/utils/api-error.utils';
import { getGroupInitials } from '../../core/utils/conversation.utils';

@Component({
  selector: 'app-join-group',
  standalone: true,
  templateUrl: './join-group.component.html',
  styleUrl: './join-group.component.css'
})
export class JoinGroupComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly groupService = inject(GroupService);
  private readonly groupPictureService = inject(GroupPictureService);

  token = '';
  preview: GroupInvitePreview | null = null;
  pictureUrl: string | null = null;
  loading = false;
  joining = false;
  errorMessage = '';

  ngOnInit(): void {
    this.token = this.route.snapshot.paramMap.get('token') ?? '';
    if (!this.token) {
      this.errorMessage = 'Neispravan pozivni link.';
      return;
    }

    this.loadPreview();
  }

  loadPreview(): void {
    this.loading = true;
    this.errorMessage = '';

    this.groupService.getInvitePreview(this.token).subscribe({
      next: (preview) => {
        this.preview = preview;
        this.loadPicture(preview.group.picture);
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Pozivni link nije validan');
        this.loading = false;
      }
    });
  }

  join(): void {
    if (!this.preview || this.joining) {
      return;
    }

    this.joining = true;
    this.errorMessage = '';

    this.groupService.joinViaInvite(this.token).subscribe({
      next: (response) => {
        this.joining = false;
        void this.router.navigate(['/chat', response.conversationId]);
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Pridruživanje grupi nije uspelo');
        this.joining = false;
      }
    });
  }

  openGroup(): void {
    if (!this.preview) {
      return;
    }

    void this.router.navigate(['/chat', this.preview.conversationId]);
  }

  groupInitials(): string {
    return this.preview ? getGroupInitials(this.preview.group.name) : '?';
  }

  private loadPicture(filename: string | null): void {
    this.pictureUrl = null;

    if (!filename) {
      return;
    }

    this.groupPictureService.getObjectUrl(filename).subscribe({
      next: (url) => {
        this.pictureUrl = url;
      }
    });
  }
}
