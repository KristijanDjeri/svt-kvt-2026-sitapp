import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { GroupResponse } from '../../../core/models/group.model';
import { GroupPictureService } from '../../../core/services/group-picture.service';
import { GroupService } from '../../../core/services/group.service';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';

@Component({
  selector: 'app-group-edit-panel',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './group-edit-panel.component.html',
  styleUrl: './group-edit-panel.component.css'
})
export class GroupEditPanelComponent implements OnChanges {
  private readonly fb = inject(FormBuilder);
  private readonly groupService = inject(GroupService);
  private readonly groupPictureService = inject(GroupPictureService);

  @Input({ required: true }) conversationId!: number;
  @Input() open = false;
  @Output() closed = new EventEmitter<void>();
  @Output() groupUpdated = new EventEmitter<void>();

  group: GroupResponse | null = null;
  loading = false;
  saving = false;
  errorMessage = '';
  picture: File | null = null;
  currentPictureUrl: string | null = null;

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', Validators.maxLength(1000)]
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['open']?.currentValue === true) {
      this.resetForm();
      this.loadGroup();
    }
  }

  loadGroup(): void {
    this.loading = true;
    this.errorMessage = '';

    this.groupService.getGroupByConversation(this.conversationId).subscribe({
      next: (group) => {
        this.group = group;
        this.form.reset({
          name: group.name,
          description: group.description ?? ''
        });
        this.loadCurrentPicture(group.picture);
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje grupe nije uspelo');
        this.loading = false;
      }
    });
  }

  onPictureSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.picture = input.files?.[0] ?? null;
  }

  save(): void {
    if (!this.group || this.saving || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { name, description } = this.form.getRawValue();
    this.saving = true;
    this.errorMessage = '';

    this.groupService
      .updateGroup(this.group.id, { name, description }, this.picture)
      .subscribe({
        next: (group) => {
          this.group = group;
          this.picture = null;
          this.saving = false;
          this.groupUpdated.emit();
          this.close();
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage = getApiErrorMessage(err, 'Ažuriranje grupe nije uspelo');
          this.saving = false;
        }
      });
  }

  close(): void {
    this.closed.emit();
  }

  private loadCurrentPicture(filename: string | null): void {
    this.currentPictureUrl = null;

    if (!filename) {
      return;
    }

    this.groupPictureService.getObjectUrl(filename).subscribe({
      next: (url) => {
        this.currentPictureUrl = url;
      }
    });
  }

  private resetForm(): void {
    this.form.reset();
    this.picture = null;
    this.currentPictureUrl = null;
    this.errorMessage = '';
  }
}
