const API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/$/, "");
const STORAGE_KEY = "quizmaster.auth";

let unauthorizedHandler = null;
let authUpdatedHandler = null;
let refreshPromise = null;

export class ApiError extends Error {
  constructor(message, status, code) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

/** Called after a silent token refresh, so the app can show the newest role and permissions. */
export function setAuthUpdatedHandler(handler) {
  authUpdatedHandler = handler;
}

export function readStoredAuth() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY));
  } catch {
    return null;
  }
}

export function storeAuth(auth) {
  try {
    if (auth) localStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
    else localStorage.removeItem(STORAGE_KEY);
  } catch {
    /* storage unavailable: the user simply has to log in again next time */
  }
}

/** Converts the backend login response into what the app keeps in the browser. */
export function toStoredAuth(data) {
  return {
    userId: data.userId,
    username: data.username,
    fullName: data.fullName,
    role: data.role,
    token: data.token,
    refreshToken: data.refreshToken,
    organizationId: data.organizationId,
    organizationName: data.organizationName,
    organizationCode: data.organizationCode,
    organizationKind: data.organizationKind,
    workspaces: data.workspaces || [],
    permissions: data.permissions || [],
  };
}

async function parseBody(response) {
  const text = await response.text();
  try {
    return text ? JSON.parse(text) : null;
  } catch {
    return text; /* plain text response */
  }
}

/**
 * Swaps the refresh token for a new access token. Only one refresh runs at a time,
 * so several requests that fail together share the same refresh.
 */
function refreshAccessToken() {
  if (refreshPromise) return refreshPromise;

  const saved = readStoredAuth();
  if (!saved?.refreshToken) return Promise.resolve(false);

  refreshPromise = (async () => {
    try {
      const response = await fetch(`${API_URL}/Auth/refresh`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken: saved.refreshToken }),
      });
      if (!response.ok) return false;
      const data = await parseBody(response);
      const auth = toStoredAuth(data);
      storeAuth(auth);
      if (authUpdatedHandler) authUpdatedHandler(auth);
      return true;
    } catch {
      return false;
    } finally {
      refreshPromise = null;
    }
  })();
  return refreshPromise;
}

/**
 * Small wrapper around fetch:
 *  - sends the JWT in the Authorization header
 *  - when the access token has expired, refreshes it once and repeats the request
 *  - turns every failure into an ApiError with a readable message
 * body can be a plain object (sent as JSON) or FormData (file upload).
 * Use responseType: "blob" for file downloads.
 */
export async function request(path, { method = "GET", body, params, auth = true, responseType = "json" } = {}, retried = false) {
  const headers = {};
  const token = readStoredAuth()?.token;
  const isForm = typeof FormData !== "undefined" && body instanceof FormData;

  if (body !== undefined && !isForm) headers["Content-Type"] = "application/json";
  if (auth && token) headers.Authorization = `Bearer ${token}`;

  const query = params ? `?${new URLSearchParams(params)}` : "";

  let response;
  try {
    response = await fetch(`${API_URL}${path}${query}`, {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    });
  } catch {
    throw new ApiError("Cannot reach the server. Please check that the backend is running.", 0);
  }

  if (response.ok) {
    if (responseType === "blob") return response.blob();
    return parseBody(response);
  }

  const data = await parseBody(response);
  const code = data && typeof data === "object" ? data.code : undefined;

  if (response.status === 401 && auth && token) {
    if (code === "TOKEN_EXPIRED" && !retried && (await refreshAccessToken())) {
      return request(path, { method, body, params, auth, responseType }, true);
    }
    if (unauthorizedHandler) unauthorizedHandler();
  }

  const message =
    (data && typeof data === "object" && data.message) ||
    (typeof data === "string" && data) ||
    (response.status === 403
      ? "You do not have permission to do this."
      : "Something went wrong. Please try again.");
  throw new ApiError(message, response.status, code);
}
