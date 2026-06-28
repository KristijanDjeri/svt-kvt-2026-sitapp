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
import { GroupMember, GroupMemberRole, GroupResponse } from '../../../core/models/group.model';
import { UserSummary } from '../../../core/models/conversation.model';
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
  private readonly groupService = inject(GroupService);
  private readonly userService = inject(UserService);

  @Input({ required: true }) conversationId!: number;
  @Input() open = false;
  @Output() closed = new EventEmitter<void>();

  group: GroupResponse | null = null;
  loading = false;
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

    this.runMemberAction(() => this.groupService.removeMember(this.group!.id, member.user.id));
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
  }
}
