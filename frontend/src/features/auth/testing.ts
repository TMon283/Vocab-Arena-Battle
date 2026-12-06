import { vi } from "vitest";

/** Minimal fake backend for auth tests: routes by "METHOD url" and records every call. */
export function fakeBackend(routes: Record<string, (body: unknown) => [number, unknown?]>) {
  const calls: { method: string; url: string; headers: Record<string, string>; body: unknown }[] =
    [];
  const fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
    const method = init?.method ?? "GET";
    const body = init?.body ? JSON.parse(String(init.body)) : undefined;
    calls.push({ method, url, headers: (init?.headers ?? {}) as Record<string, string>, body });
    if (url === "/api/v1/auth/csrf") {
      return new Response(JSON.stringify({ headerName: "X-CSRF-TOKEN", token: "t-1" }), {
        status: 200,
      });
    }
    const route = routes[`${method} ${url}`];
    if (!route) return new Response(null, { status: 404 });
    const [status, payload] = route(body);
    return new Response(payload === undefined ? null : JSON.stringify(payload), { status });
  });
  vi.stubGlobal("fetch", fetchMock);
  return calls;
}

export const ME = {
  id: "a-1",
  nickname: "Bé Na",
  avatarKey: "avatar-3",
  provider: "LOCAL",
  needsProfile: false,
};
