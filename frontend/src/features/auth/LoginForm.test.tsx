import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import LoginForm from "./LoginForm";
import { fakeBackend, ME } from "./testing";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push, replace: push }) }));

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  push.mockReset();
});

function fill(login: string, password: string) {
  fireEvent.change(screen.getByLabelText("Tên đăng nhập"), { target: { value: login } });
  fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: password } });
  fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));
}

describe("Login", () => {
  it("signs in with a CSRF token and goes to the home page", async () => {
    const calls = fakeBackend({ "POST /api/v1/auth/login": () => [200, ME] });
    render(<LoginForm />);

    fill("minh_2012", "secret-pass-1");

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/"));
    const login = calls.find((c) => c.url === "/api/v1/auth/login")!;
    expect(login.headers["X-CSRF-TOKEN"]).toBe("t-1");
    expect(login.body).toEqual({ loginName: "minh_2012", password: "secret-pass-1" });
  });

  it("shows one message for a wrong name or password", async () => {
    fakeBackend({ "POST /api/v1/auth/login": () => [401, { error: "x" }] });
    render(<LoginForm />);

    fill("minh_2012", "wrong-pass");

    expect((await screen.findByRole("alert")).textContent).toBe("Sai tên đăng nhập hoặc mật khẩu.");
    expect(push).not.toHaveBeenCalled();
  });

  it("explains the temporary lock after too many attempts", async () => {
    fakeBackend({ "POST /api/v1/auth/login": () => [429, { error: "x" }] });
    render(<LoginForm />);

    fill("minh_2012", "wrong-pass");

    expect((await screen.findByRole("alert")).textContent).toContain("15 phút");
  });

  it("offers Google sign-in only when it is enabled", () => {
    fakeBackend({});
    const { rerender } = render(<LoginForm googleEnabled={false} />);
    expect(screen.queryByRole("link", { name: /Google/ })).toBeNull();

    rerender(<LoginForm googleEnabled />);

    expect(screen.getByRole("link", { name: /Google/ }).getAttribute("href")).toBe(
      "/oauth2/authorization/google",
    );
  });
});
