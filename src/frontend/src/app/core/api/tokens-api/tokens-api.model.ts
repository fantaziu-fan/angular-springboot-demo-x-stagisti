// Models for the session token API — mirrors BE DTOs.

export interface TokenResponse {
  response_code: number;
  response_message: string;
  token: string;
}
