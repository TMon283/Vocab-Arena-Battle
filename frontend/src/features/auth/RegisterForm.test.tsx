import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import RegisterForm from "./RegisterForm";
import { fakeBackend, ME } from "./testing";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push, replace: push }) }));

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  push.mockReset();
});

function fill(login: string, password: string, nickname: string) {
  fireEvent.change(screen.getByLabelText("Tên đăng nhập"), { target: { value: login } });
  fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: password } });
  fireEvent.change(screen.getByLabelText("Biệt danh"), { target: { value: nickname } });
  fireEvent.click(screen.getByRole("radio", { name: "Ảnh đại diện 5" }));
  fireEvent.click(screen.getByRole("button", { name: "Tạo tài khoản" }));
}

describe("Register", () => {
  it("creates the account with the chosen avatar and goes home", async () => {
    const calls = fakeBackend({ "POST /api/v1/auth/register": () => [201, ME] });
    render(<RegisterForm />);

    fill("Minh_2012", "secret-pass-1", "Bé Na");

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/"));
    expect(calls.find((c) => c.url === "/api/v1/auth/register")!.body).toEqual({
      loginName: "minh_2012",
      password: "secret-pass-1",
      nickname: "Bé Na",
      avatarKey: "avatar-5",
    });
  });

  it("checks the rules before calling the server", async () => {
    const calls = fakeBackend({});
    render(<RegisterForm />);

    fill("ab", "short", "A");

    expect(screen.getByText(/3–20 ký tự/)).toBeTruthy();
    expect(screen.getByText(/ít nhất 8 ký tự/)).toBeTruthy();
    expect(screen.getByText(/2–16 ký tự/)).toBeTruthy();
    expect(calls.filter((c) => c.method === "POST")).toHaveLength(0);
  });

  it("says when the login name is taken", async () => {
    fakeBackend({ "POST /api/v1/auth/register": () => [409, { error: "x" }] });
    render(<RegisterForm />);

    fill("minh_2012", "secret-pass-1", "Bé Na");

    expect((await screen.findByRole("alert")).textContent).toBe(
      "Tên đăng nhập này đã có người dùng. Hãy chọn tên khác.",
    );
  });
});
