/** Tipi e chiamate allineati ad AuthController, SecurityConfig e AdminUserController. */
import { apiGet, apiPost, apiPostForm } from "./client";

/** entity Role */
export type Role = "ADMIN" | "USER";

/** CurrentUserDto (GET /api/auth/me) */
export interface CurrentUser {
  username: string;
  role: Role;
}

/** AppUserDto (GET/POST /api/admin/users) */
export interface AppUser {
  id: number;
  username: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

/** UserCreateRequest */
export interface UserCreateRequest {
  username: string;
  password: string;
  role: Role;
}

export const adminUsersPath = "/admin/users";

export const roleLabel: Record<Role, string> = {
  ADMIN: "Amministratore",
  USER: "Utente",
};

/** Fa creare al backend il cookie XSRF-TOKEN, necessario per il POST di login. */
export async function fetchCsrfCookie(): Promise<void> {
  await apiGet<void>("/auth/csrf");
}

/** Utente della sessione; ApiError 401 se non autenticato. */
export async function fetchCurrentUser(): Promise<CurrentUser> {
  return (await apiGet<CurrentUser>("/auth/me")).data;
}

/** 204 se le credenziali sono giuste; ApiError 401 (credenziali), 403 (CSRF), 503 (database). */
export async function loginRequest(username: string, password: string): Promise<void> {
  await apiPostForm<void>("/auth/login", new URLSearchParams({ username, password }));
}

export async function logoutRequest(): Promise<void> {
  await apiPost<void>("/auth/logout");
}
