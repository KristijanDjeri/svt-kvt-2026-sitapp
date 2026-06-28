import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { GroupService } from '../../../core/services/group.service';
import { UserService } from '../../../core/services/user.service';
import { UserSummary } from '../../../core/models/conversation.model';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';

@Component({
  selector: 'app-create-group',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './create-group.component.html',
  styleUrl: './create-group.component.css'
})
export class CreateGroupComponent {
  private readonly fb = inject(FormBuilder);
  private readonly groupService = inject(GroupService);
  private readonly userService = inject(UserService);

  groupCreated = output<number>();

  selectedMembers: UserSummary[] = [];
  searchResults: UserSummary[] = [];
  picture: File | null = null;
  searching = false;
  creating = false;
  hasSearched = false;
  errorMessage = '';

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', Validators.maxLength(1000)],
    memberQuery: ['']
  });

  searchMembers(): void {
    const q = this.form.controls.memberQuery.value.trim();
    if (!q || this.searching) {
      return;
    }

    this.searching = true;
    this.errorMessage = '';
    this.hasSearched = false;

    this.userService.searchUsers(q).subscribe({
      next: (users) => {
        this.searchResults = users.filter(
          (user) => !this.selectedMembers.some((member) => member.id === user.id)
        );
        this.hasSearched = true;
        this.searching = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Pretraga članova nije uspela');
        this.searching = false;
      }
    });
  }

  addMember(user: UserSummary): void {
    if (this.selectedMembers.some((member) => member.id === user.id)) {
      return;
    }

    this.selectedMembers = [...this.selectedMembers, user];
    this.searchResults = this.searchResults.filter((result) => result.id !== user.id);
  }

  removeMember(userId: number): void {
    this.selectedMembers = this.selectedMembers.filter((member) => member.id !== userId);
  }

  onPictureSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.picture = input.files?.[0] ?? null;
  }

  createGroup(): void {
    if (this.form.invalid || this.creating) {
      this.form.markAllAsTouched();
      return;
    }

    const { name, description } = this.form.getRawValue();
    this.creating = true;
    this.errorMessage = '';

    this.groupService
      .createGroup(
        {
          name: name.trim(),
          description: description.trim() || undefined,
          memberIds: this.selectedMembers.map((member) => member.id)
        },
        this.picture
      )
      .subscribe({
        next: (group) => {
          this.creating = false;
          this.groupCreated.emit(group.conversationId);
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage = getApiErrorMessage(err, 'Kreiranje grupe nije uspelo');
          this.creating = false;
        }
      });
  }

  memberLabel(user: UserSummary): string {
    return `${user.firstName} ${user.lastName}`;
  }
}
