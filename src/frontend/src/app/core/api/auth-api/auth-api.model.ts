// Models for the auth API — mirrors BE DTOs.

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  email: string;
  role: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
}
