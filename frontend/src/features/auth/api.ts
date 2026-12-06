// Accounts API client. Contract: docs/api/AUTH_API.md

export interface Me {
  id: string;
  nickname: string | null;
  avatarKey: string | null;
  provider: "LOCAL" | "GOOGLE";
  needsProfile: boolean;
}

/** Error with a message that is safe to show to players. */
export class AuthError extends Error {
  constructor(
    message: string,
    readonly status: number | null,
  ) {
    super(message);
  }
}

const NETWORK = "Không kết nối được máy chủ. Hãy thử lại sau.";
const DEFAULT = "Máy chủ đang gặp lỗi. Hãy thử lại sau.";

export async function call<T>(
  method: string,
  url: string,
  body?: unknown,
  messages: Record<number, string> = {},
): Promise<T> {
  let res: Response;
  try {
    const headers: Record<string, string> = {};
    if (method !== "GET") {
      // Spring Security CSRF protection: fetch a fresh token for every write (the session id changes on sign-in).
      const csrf = (await (await fetch("/api/v1/auth/csrf")).json()) as {
        headerName: string;
        token: string;
      };
      headers[csrf.headerName] = csrf.token;
      if (body !== undefined) headers["Content-Type"] = "application/json";
    }
    res = await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new AuthError(NETWORK, null);
  }
  if (!res.ok) throw new AuthError(messages[res.status] ?? DEFAULT, res.status);
  return (res.status === 204 ? undefined : await res.json()) as T;
}

const INVALID =
  "Thông tin chưa hợp lệ. Hãy kiểm tra lại (biệt danh có thể chứa từ không được phép).";

export const authApi = {
  /** The signed-in player, or null for a guest. */
  async me(): Promise<Me | null> {
    try {
      return await call<Me>("GET", "/api/v1/me");
    } catch (e) {
      if (e instanceof AuthError && e.status === 401) return null;
      throw e;
    }
  },
  login: (loginName: string, password: string) =>
    call<Me>(
      "POST",
      "/api/v1/auth/login",
      { loginName, password },
      {
        401: "Sai tên đăng nhập hoặc mật khẩu.",
        429: "Bạn đã nhập sai quá nhiều lần. Hãy thử lại sau 15 phút.",
      },
    ),
  register: (loginName: string, password: string, nickname: string, avatarKey: string) =>
    call<Me>(
      "POST",
      "/api/v1/auth/register",
      { loginName, password, nickname, avatarKey },
      { 400: INVALID, 409: "Tên đăng nhập này đã có người dùng. Hãy chọn tên khác." },
    ),
  updateProfile: (nickname: string, avatarKey: string) =>
    call<Me>("PUT", "/api/v1/me/profile", { nickname, avatarKey }, { 400: INVALID }),
  logout: () => call<void>("POST", "/api/v1/auth/logout"),
};
