export type Role = 'VIEWER' | 'MEMBER' | 'ADMIN' | 'OWNER';

export interface User {
  id: number;
  email: string;
  username: string;
  createdAt: string;
}

export interface UserSummary {
  id: number;
  username: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: User;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Workspace {
  id: number;
  name: string;
  role: Role;
  memberCount: number;
  createdAt: string;
}

export interface Member {
  userId: number;
  username: string;
  email: string;
  role: Role;
  joinedAt: string;
}

export interface Invitation {
  id: number;
  email: string;
  role: Role;
  status: 'PENDING' | 'ACCEPTED' | 'EXPIRED';
  expiresAt: string;
  createdAt: string;
}

export interface CreatedInvitation {
  invitation: Invitation;
  token: string;
}

export interface InvitationPreview {
  workspaceName: string;
  email: string;
  role: Role;
  expiresAt: string;
}

export interface Board {
  id: number;
  workspaceId: number;
  title: string;
  color: string;
  archived: boolean;
  updatedAt: string;
}

export interface Label {
  id: number;
  name: string;
  color: string;
}

export interface CardSummary {
  id: number;
  listId: number;
  title: string;
  position: number;
  dueDate?: string;
  assignee?: UserSummary;
  labelIds: number[];
  hasDescription: boolean;
  checklistTotal: number;
  checklistDone: number;
  commentCount: number;
  version: number;
}

export interface Column {
  id: number;
  title: string;
  position: number;
  cards: CardSummary[];
}

export interface BoardDetail {
  board: Board;
  role: Role;
  lists: Column[];
  labels: Label[];
  members: UserSummary[];
}

export interface ChecklistItem {
  id: number;
  text: string;
  done: boolean;
}

export interface CardDetail {
  id: number;
  boardId: number;
  listId: number;
  title: string;
  description?: string;
  dueDate?: string;
  assignee?: UserSummary;
  labelIds: number[];
  checklist: ChecklistItem[];
  archived: boolean;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface CardUpdate {
  title: string;
  description: string | null;
  dueDate: string | null;
  assigneeId: number | null;
  version: number;
}

export interface Comment {
  id: number;
  author?: UserSummary;
  content: string;
  createdAt: string;
  editedAt?: string;
}

export interface Activity {
  id: number;
  cardId?: number;
  actor?: UserSummary;
  type: string;
  payload: Record<string, unknown>;
  createdAt: string;
}

export interface AppNotification {
  id: number;
  type: 'ASSIGNED' | 'MENTIONED' | 'DUE_SOON';
  payload: {
    boardId: number;
    cardId: number;
    cardTitle: string;
    actor?: string;
    dueDate?: string;
  };
  read: boolean;
  createdAt: string;
}

export interface BoardMessage {
  type: string;
  boardId: number;
  cardId?: number;
  actorId: number;
  payload: Record<string, unknown>;
}

export interface SearchCriteria {
  q?: string;
  assigneeId?: number;
  labelId?: number;
  due?: 'OVERDUE' | 'NEXT_DAY' | 'NEXT_WEEK' | 'NONE';
  archived?: boolean;
}
