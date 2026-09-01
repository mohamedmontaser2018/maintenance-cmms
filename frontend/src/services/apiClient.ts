import { API_BASE_URL } from "@/utils/env";
import { ApiError } from "@/utils/apiError";
import { ApiErrorBody, LoginResponse } from "@/types/api";

const ACCESS_TOKEN_KEY = "cmms_access_token";
const REFRESH_TOKEN_KEY = "cmms_refresh_token";

export function getAccessToken(): string | null {
  if (typeof window === "undefined") return null;
  return window.localStorage.getItem(ACCESS_TOKEN_KEY);
}

export function setAccessToken(token: string | null) {
  if (typeof window === "undefined") return;
  if (token) {
    window.localStorage.setItem(ACCESS_TOKEN_KEY, token);
  } else {
    window.localStorage.removeItem(ACCESS_TOKEN_KEY);
  }
}

export function getRefreshToken(): string | null {
  if (typeof window === "undefined") return null;
  return window.localStorage.getItem(REFRESH_TOKEN_KEY);
}

export function setRefreshToken(token: string | null) {
  if (typeof window === "undefined") return;
  if (token) {
    window.localStorage.setItem(REFRESH_TOKEN_KEY, token);
  } else {
    window.localStorage.removeItem(REFRESH_TOKEN_KEY);
  }
}

interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  auth?: boolean;
}

async function rawFetch(path: string, method: string, body: unknown, token: string | null) {
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (token) headers["Authorization"] = `Bearer ${token}`;
  return fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
    cache: "no-store",
  });
}

// The access token is short-lived (15 min). A single automatic refresh
// retry here means a session doesn't die mid-workday just because a
// dispatcher left a tab open past the token TTL.
let refreshInFlight: Promise<string | null> | null = null;

async function tryRefresh(): Promise<string | null> {
  if (refreshInFlight) return refreshInFlight;
  refreshInFlight = (async () => {
    const refreshToken = getRefreshToken();
    if (!refreshToken) return null;
    try {
      const res = await rawFetch("/api/auth/refresh", "POST", { refreshToken }, null);
      if (!res.ok) return null;
      const data = (await res.json()) as LoginResponse;
      setAccessToken(data.accessToken);
      setRefreshToken(data.refreshToken);
      return data.accessToken;
    } catch {
      return null;
    } finally {
      refreshInFlight = null;
    }
  })();
  return refreshInFlight;
}

function clearSession() {
  setAccessToken(null);
  setRefreshToken(null);
  if (typeof window !== "undefined") {
    window.localStorage.removeItem("cmms_session");
  }
}

/**
 * Thin fetch wrapper. Every call the web app makes goes through the Spring
 * Boot REST API at API_BASE_URL - the browser never talks to Postgres.
 */
export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = "GET", body, auth = true } = options;

  let res = await rawFetch(path, method, body, auth ? getAccessToken() : null);

  if (res.status === 401 && auth && getRefreshToken()) {
    const newToken = await tryRefresh();
    if (newToken) {
      res = await rawFetch(path, method, body, newToken);
    } else {
      clearSession();
    }
  }

  if (!res.ok) {
    let errorBody: ApiErrorBody | null = null;
    try {
      errorBody = await res.json();
    } catch {
      // response had no JSON body
    }
    throw new ApiError(res.status, errorBody, `Request to ${path} failed with ${res.status}`);
  }

  if (res.status === 204) {
    return undefined as T;
  }
  return (await res.json()) as T;
}
