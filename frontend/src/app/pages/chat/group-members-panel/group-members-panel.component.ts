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
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { GroupMember, GroupMemberRole, GroupInviteLink, GroupResponse } from '../../../core/models/group.model';
import { UserSummary } from '../../../core/models/conversation.model';
import { AuthService } from '../../../core/services/auth.service';
import { GroupService } from '../../../core/services/group.service';
import { UserService } from '../../../core/services/user.service';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';

@Component({
  selector: 'app-group-members-panel',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './group-members-panel.component.html',
  styleUrl: './group-members-panel.component.css'
})
export class GroupMembersPanelComponent implements OnChanges {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly groupService = inject(GroupService);
  private readonly userService = inject(UserService);

  @Input({ required: true }) conversationId!: number;
  @Input() open = false;
  @Output() closed = new EventEmitter<void>();
  @Output() leftGroup = new EventEmitter<void>();

  group: GroupResponse | null = null;
  inviteLink: GroupInviteLink | null = null;
  loading = false;
  inviteLoading = false;
  inviteActionInFlight = false;
  copyMessage = '';
  actionInFlight = false;
  searching = false;
  hasSearched = false;
  searchResults: UserSummary[] = [];
  errorMessage = '';

  form = this.fb.nonNullable.group({
    memberQuery: ['']
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['open']?.currentValue === true) {
      this.resetSearch();
      this.loadGroup();
    }
  }

  loadGroup(): void {
    this.loading = true;
    this.errorMessage = '';

    this.groupService.getGroupByConversation(this.conversationId).subscribe({
      next: (group) => {
        this.group = group;
        this.loading = false;
        this.loadInviteLink();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje grupe nije uspelo');
        this.loading = false;
      }
    });
  }

  searchMembers(): void {
    const q = this.form.controls.memberQuery.value.trim();
    if (!q || this.searching || !this.group) {
      return;
    }

    this.searching = true;
    this.errorMessage = '';
    this.hasSearched = false;

    this.userService.searchUsers(q).subscribe({
      next: (users) => {
        const memberIds = new Set(this.group?.members.map((member) => member.user.id));
        this.searchResults = users.filter((user) => !memberIds.has(user.id));
        this.hasSearched = true;
        this.searching = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Pretraga korisnika nije uspela');
        this.searching = false;
      }
    });
  }

  addMember(user: UserSummary): void {
    if (!this.group || this.actionInFlight) {
      return;
    }

    this.actionInFlight = true;
    this.errorMessage = '';

    this.groupService.addMember(this.group.id, user.id).subscribe({
      next: (group) => {
        this.group = group;
        this.searchResults = this.searchResults.filter((result) => result.id !== user.id);
        this.actionInFlight = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Dodavanje člana nije uspelo');
        this.actionInFlight = false;
      }
    });
  }

  removeMember(member: GroupMember): void {
    if (!this.group || this.actionInFlight || !this.canRemoveMember(member)) {
      return;
    }

    const leavingSelf = member.user.id === this.currentUserId();
    this.actionInFlight = true;
    this.errorMessage = '';

    this.groupService.removeMember(this.group.id, member.user.id).subscribe({
      next: (group) => {
        this.actionInFlight = false;
        if (leavingSelf) {
          this.leftGroup.emit();
          return;
        }
        this.group = group;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Akcija nije uspela');
        this.actionInFlight = false;
      }
    });
  }

  promoteMember(member: GroupMember): void {
    if (!this.group || this.actionInFlight || member.role !== 'MEMBER') {
      return;
    }

    this.runMemberAction(() =>
      this.groupService.updateMemberRole(this.group!.id, member.user.id, 'ADMIN')
    );
  }

  demoteMember(member: GroupMember): void {
    if (!this.group || this.actionInFlight || !this.canDemote(member)) {
      return;
    }

    this.runMemberAction(() =>
      this.groupService.updateMemberRole(this.group!.id, member.user.id, 'MEMBER')
    );
  }

  close(): void {
    this.closed.emit();
  }

  inviteUrl(): string {
    if (!this.inviteLink) {
      return '';
    }

    return `${window.location.origin}/invite/${this.inviteLink.token}`;
  }

  createInviteLink(): void {
    if (!this.group || this.inviteActionInFlight) {
      return;
    }

    this.inviteActionInFlight = true;
    this.errorMessage = '';
    this.copyMessage = '';

    this.groupService.createInviteLink(this.group.id).subscribe({
      next: (link) => {
        this.inviteLink = link;
        this.inviteActionInFlight = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Generisanje linka nije uspelo');
        this.inviteActionInFlight = false;
      }
    });
  }

  revokeInviteLink(): void {
    if (!this.group || this.inviteActionInFlight || !this.inviteLink) {
      return;
    }

    this.inviteActionInFlight = true;
    this.errorMessage = '';
    this.copyMessage = '';

    this.groupService.revokeInviteLink(this.group.id).subscribe({
      next: () => {
        this.inviteLink = null;
        this.inviteActionInFlight = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Opoziv linka nije uspeo');
        this.inviteActionInFlight = false;
      }
    });
  }

  async copyInviteLink(): Promise<void> {
    const url = this.inviteUrl();
    if (!url) {
      return;
    }

    try {
      await navigator.clipboard.writeText(url);
      this.copyMessage = 'Link je kopiran.';
    } catch {
      this.copyMessage = 'Kopiranje nije uspelo.';
    }
  }

  memberLabel(user: UserSummary): string {
    return `${user.firstName} ${user.lastName}`;
  }

  roleLabel(role: GroupMemberRole): string {
    return role === 'ADMIN' ? 'Admin' : 'Član';
  }

  adminCount(): number {
    return this.group?.members.filter((member) => member.role === 'ADMIN').length ?? 0;
  }

  canRemoveMember(member: GroupMember): boolean {
    return member.role !== 'ADMIN' || this.adminCount() > 1;
  }

  canDemote(member: GroupMember): boolean {
    return member.role === 'ADMIN' && this.adminCount() > 1;
  }

  currentUserId(): number {
    return this.auth.getUser()?.id ?? 0;
  }

  removeButtonLabel(member: GroupMember): string {
    return member.user.id === this.currentUserId() ? 'Napusti' : 'Ukloni';
  }

  private runMemberAction(action: () => ReturnType<GroupService['removeMember']>): void {
    this.actionInFlight = true;
    this.errorMessage = '';

    action().subscribe({
      next: (group) => {
        this.group = group;
        this.actionInFlight = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Akcija nije uspela');
        this.actionInFlight = false;
      }
    });
  }

  private resetSearch(): void {
    this.form.reset();
    this.searchResults = [];
    this.hasSearched = false;
    this.errorMessage = '';
    this.inviteLink = null;
    this.copyMessage = '';
  }

  private loadInviteLink(): void {
    if (!this.group) {
      return;
    }

    this.inviteLoading = true;

    this.groupService.getActiveInviteLink(this.group.id).subscribe({
      next: (link) => {
        this.inviteLink = link;
        this.inviteLoading = false;
      },
      error: () => {
        this.inviteLink = null;
        this.inviteLoading = false;
      }
    });
  }
}
