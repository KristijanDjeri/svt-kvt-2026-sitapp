import { UserSummary } from './conversation.model';

export type GroupMemberRole = 'MEMBER' | 'ADMIN';

export interface GroupSummary {
  id: number;
  name: string;
  description: string | null;
  picture: string | null;
}

export interface GroupMember {
  user: UserSummary;
  role: GroupMemberRole;
}

export interface GroupResponse {
  id: number;
  conversationId: number;
  name: string;
  description: string | null;
  picture: string | null;
  createdBy: UserSummary;
  createdAt: string;
  members: GroupMember[];
}

export interface CreateGroupRequest {
  name: string;
  description?: string;
  memberIds: number[];
}

export interface UpdateGroupRequest {
  name: string;
  description: string;
}

export interface GroupInviteLink {
  token: string;
  createdAt: string;
  active: boolean;
}

export interface GroupInvitePreview {
  group: GroupSummary;
  conversationId: number;
  memberCount: number;
  alreadyMember: boolean;
}

export interface JoinGroupInviteResponse {
  groupId: number;
  conversationId: number;
  groupName: string;
  alreadyMember: boolean;
}
