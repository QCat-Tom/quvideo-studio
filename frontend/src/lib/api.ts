import type { ApiErrorBody } from "@/lib/types";

export const AUTH_UNAUTHORIZED_EVENT = "studio:unauthorized";

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors?: Record<string, string>;

  constructor(status: number, code: string, message: string, fieldErrors?: Record<string, string>) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError;
}

function handleUnauthorized() {
  if (typeof window === "undefined") {
    return;
  }
  window.dispatchEvent(new Event(AUTH_UNAUTHORIZED_EVENT));
  if (window.location.pathname !== "/login") {
    window.location.assign("/login");
  }
}

/**
 * 统一请求封装：携带同源 Cookie、解析 JSON，非 2xx 抛出 ApiError。
 * 登录接口自身的 401 属于业务结果，不触发登录态清空与跳转。
 */
export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (init.body !== undefined && !(init.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  let response: Response;
  try {
    response = await fetch(path, {
      ...init,
      headers,
      credentials: "include",
      cache: "no-store",
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") {
      throw error;
    }
    throw new ApiError(0, "NETWORK_ERROR", "无法连接服务器，请确认后端服务已启动");
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const contentType = response.headers.get("content-type") ?? "";
  const body: unknown = contentType.includes("application/json")
    ? await response.json().catch(() => null)
    : null;

  if (!response.ok) {
    const errorBody = (body ?? {}) as Partial<ApiErrorBody>;
    if (response.status === 401 && path !== "/api/auth/login") {
      handleUnauthorized();
    }
    throw new ApiError(
      response.status,
      errorBody.code ?? "UNKNOWN_ERROR",
      errorBody.message ?? `请求失败（${response.status}）`,
      errorBody.fieldErrors,
    );
  }

  return body as T;
}
