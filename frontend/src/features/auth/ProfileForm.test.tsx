import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import ProfileForm from "./ProfileForm";
import { fakeBackend, ME } from "./testing";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push, replace: push }) }));

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  push.mockReset();
});

describe("Profile", () => {
  it("lets a new Google player pick a nickname and avatar", async () => {
    const calls = fakeBackend({
      "GET /api/v1/me": () => [
        200,
        { ...ME, nickname: null, avatarKey: null, provider: "GOOGLE", needsProfile: true },
      ],
      "PUT /api/v1/me/profile": () => [200, ME],
    });
    render(<ProfileForm />);

    fireEvent.change(await screen.findByLabelText("Biệt danh"), { target: { value: "Lửa Đỏ" } });
    fireEvent.click(screen.getByRole("radio", { name: "Ảnh đại diện 2" }));
    fireEvent.click(screen.getByRole("button", { name: "Lưu hồ sơ" }));

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/"));
    const put = calls.find((c) => c.method === "PUT")!;
    expect(put.body).toEqual({ nickname: "Lửa Đỏ", avatarKey: "avatar-2" });
    expect(put.headers["X-CSRF-TOKEN"]).toBe("t-1");
  });

  it("sends visitors who are not signed in to the login page", async () => {
    fakeBackend({ "GET /api/v1/me": () => [401, { error: "x" }] });
    render(<ProfileForm />);

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/login"));
  });
});
