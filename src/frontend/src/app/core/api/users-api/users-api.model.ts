// Models for the users API — mirrors BE DTOs.

export type UserRole = 'viewer' | 'editor' | 'admin';

export interface UserDto {
  id: number;
  email: string;
  role: UserRole;
  createdAt: number; // epoch seconds
}

export interface CreateUserRequest {
  email: string;
  password: string;
  role: UserRole;
}
