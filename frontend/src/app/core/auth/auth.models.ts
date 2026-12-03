export type Role = 'ANALYST' | 'APPROVER';

export interface CurrentUser {
  username: string;
  roles: Role[];
}
