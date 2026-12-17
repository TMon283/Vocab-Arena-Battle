import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fakeBackend, ME } from "@/features/auth/testing";
import RoomsApp from "./RoomsApp";

// Next keeps one router object across renders; the mock must too.
const { push, router } = vi.hoisted(() => {
  const push = vi.fn();
  return { push, router: { push, replace: push } };
});
vi.mock("next/navigation", () => ({ useRouter: () => router }));

/** Stand-in for the browser WebSocket: tests push server events with `emit`. */
class FakeSocket {
  static last: FakeSocket;
  onmessage: ((m: { data: string }) => void) | null = null;
  onclose: (() => void) | null = null;
  closed = false;
  sent: string[] = [];
  static sequence = 0;
  constructor(readonly url: string) {
    FakeSocket.last = this;
  }
  emit(eventType: string, payload: unknown) {
    const envelope = {
      version: 1,
      eventType,
      sequence: ++FakeSocket.sequence,
      serverTimestamp: new Date().toISOString(),
      payload,
    };
    act(() => this.onmessage?.({ data: JSON.stringify(envelope) }));
  }
  send(data: string) {
    this.sent.push(data);
  }
  close() {
    this.closed = true;
  }
}

beforeEach(() => {
  vi.stubGlobal("WebSocket", FakeSocket);
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  push.mockReset();
});

const HOST = { nickname: "Bé Na", avatarKey: "avatar-3", ready: false };
const ROOM = {
  code: "ABC234",
  state: "OPEN",
  you: "HOST",
  host: HOST,
  guest: null,
  topic: "animals",
  level: "A1",
  direction: "VI_TO_EN",
  bothReady: false,
};
const skill = (code: string, displayName: string, type: string) => ({
  code,
  displayName,
  type,
  animationKey: code,
  vfxKey: code,
  sfxKey: code,
  durationMs: 800,
});
const CHARACTERS = [
  {
    code: "akira",
    displayName: "Akira",
    title: "Ice-Lightning Mage",
    element: "ICE_LIGHTNING",
    shortBio: "Pháp sư băng–sét.",
    skills: [
      skill("thunder_shard", "Thunder Shard", "BASIC"),
      skill("glacial_storm", "Glacial Storm", "ULTIMATE"),
    ],
  },
  {
    code: "yuna",
    displayName: "Yuna",
    title: "Frost Mage",
    element: "ICE",
    shortBio: "Pháp sư băng.",
    skills: [
      skill("frost_needle", "Frost Needle", "BASIC"),
      skill("crystal_blizzard", "Crystal Blizzard", "ULTIMATE"),
    ],
  },
];
const OPTIONS = [{ topic: "animals", level: "A1", wordCount: 20 }];

describe("Private rooms", () => {
  it("creates a room and shows the guest once they join", async () => {
    const calls = fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/characters": () => [200, CHARACTERS],
      "GET /api/v1/rooms/current": () => [404, { error: "NOT_FOUND" }],
      "POST /api/v1/rooms": () => [201, ROOM],
    });
    render(<RoomsApp />);

    fireEvent.click(await screen.findByRole("radio", { name: "Việt → Anh" }));
    fireEvent.click(screen.getByRole("button", { name: "Tạo phòng" }));

    expect(await screen.findByRole("heading", { name: "Phòng ABC234" })).toBeTruthy();
    const post = calls.find((c) => c.method === "POST" && c.url === "/api/v1/rooms")!;
    expect(post.body).toEqual({ topic: "animals", level: "A1", direction: "VI_TO_EN" });
    expect(post.headers["X-CSRF-TOKEN"]).toBe("t-1");

    FakeSocket.last.emit("ROOM_UPDATED", {
      ...ROOM,
      state: "FULL",
      guest: { nickname: "Lửa Đỏ", avatarKey: "avatar-1", ready: true },
    });
    expect(await screen.findByText(/Lửa Đỏ/)).toBeTruthy();
    expect(FakeSocket.last.url).toBe(`ws://${window.location.host}/ws`);
  });

  it("returns a removed guest to the room form with an explanation", async () => {
    fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/characters": () => [200, CHARACTERS],
      "GET /api/v1/rooms/current": () => [200, { ...ROOM, you: "GUEST" }],
    });
    render(<RoomsApp />);
    await screen.findByRole("heading", { name: "Phòng ABC234" });

    FakeSocket.last.emit("ROOM_LEFT", null);

    expect((await screen.findByRole("alert")).textContent).toMatch("không còn ở trong phòng");
    expect(FakeSocket.last.closed).toBe(true);
  });

  it("explains a wrong room code", async () => {
    fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/characters": () => [200, CHARACTERS],
      "GET /api/v1/rooms/current": () => [404],
      "POST /api/v1/rooms/join": () => [404, { error: "NOT_FOUND" }],
    });
    render(<RoomsApp />);

    fireEvent.change(await screen.findByLabelText("Mã phòng"), { target: { value: "zzzzzz" } });
    fireEvent.click(screen.getByRole("button", { name: "Vào phòng" }));

    expect((await screen.findByRole("alert")).textContent).toMatch("Không tìm thấy phòng");
  });

  it("sends players without a nickname to the profile page", async () => {
    fakeBackend({ "GET /api/v1/me": () => [200, { ...ME, needsProfile: true }] });
    render(<RoomsApp />);

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/profile"));
  });

  it("plays the battle over the socket and shows the result with a rematch button", async () => {
    const GUEST = { nickname: "Lửa Đỏ", avatarKey: "avatar-1", ready: false };
    const calls = fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/characters": () => [200, CHARACTERS],
      "GET /api/v1/rooms/current": () => [200, { ...ROOM, state: "IN_MATCH", guest: GUEST }],
      "POST /api/v1/rooms/current/ready": () => [200, ROOM],
    });
    render(<RoomsApp />);
    await screen.findByRole("region", { name: "Trận đấu" });
    const socket = FakeSocket.last;
    const soon = new Date(Date.now() + 12000).toISOString();
    const q1 = {
      number: 1,
      prompt: "cat",
      options: [
        { id: "a", text: "con mèo" },
        { id: "b", text: "con chó" },
      ],
      deadline: soon,
    };
    socket.emit("BATTLE_STATE", {
      status: "IN_PROGRESS",
      startsAt: soon,
      yourStatus: "ANSWERING",
      yourCorrect: 0,
      yourStreak: 0,
      stunEndsAt: null,
      question: q1,
      opponentStatus: "ANSWERING",
      opponentCorrect: 0,
    });

    fireEvent.click(screen.getByRole("button", { name: "con mèo" }));
    expect(JSON.parse(socket.sent[0])).toMatchObject({
      type: "BATTLE_ANSWER_SUBMIT",
      questionNumber: 1,
      optionId: "a",
    });
    expect((screen.getByRole("button", { name: "con chó" }) as HTMLButtonElement).disabled).toBe(
      true,
    );

    socket.emit("ANSWER_RESULT", { questionNumber: 1, outcome: "CORRECT", correctOptionId: "a" });
    socket.emit("BASIC_ATTACK_EVENT", {
      side: "YOU",
      questionNumber: 1,
      characterId: "akira",
      skillId: "thunder_shard",
    });
    socket.emit("QUESTION_STARTED", { ...q1, number: 2, prompt: "dog" });
    expect(screen.getByText("Câu 1: Chính xác!")).toBeTruthy();
    expect(screen.getByText("⚡ Bạn (Akira) tung Thunder Shard!")).toBeTruthy();
    expect(screen.getByRole("heading", { name: "dog" })).toBeTruthy();

    const stats = { correct: 14, wrong: 1, timeout: 0, longestStreak: 9, completionTimeMs: 61200 };
    socket.emit("BATTLE_RESULT", {
      outcome: "WIN",
      you: stats,
      opponent: { ...stats, correct: 10 },
      review: [
        {
          questionNumber: 7,
          prompt: "fish",
          correctText: "con cá",
          yourText: "con gà",
          outcome: "WRONG",
        },
      ],
    });
    socket.emit("ROOM_UPDATED", { ...ROOM, state: "AFTER_MATCH", guest: GUEST });

    expect(await screen.findByText("🏆 Chiến thắng!")).toBeTruthy();
    expect(screen.getByText("fish → con cá (bạn chọn: con gà)")).toBeTruthy();
    fireEvent.click(screen.getByRole("button", { name: "Đấu lại" }));
    await vi.waitFor(() =>
      expect(calls.find((c) => c.url === "/api/v1/rooms/current/ready")?.body).toEqual({
        ready: true,
      }),
    );
  });

  it("lets each player pick a character and LOCK IN before the battle", async () => {
    fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/characters": () => [200, CHARACTERS],
      "GET /api/v1/rooms/current": () => [200, { ...ROOM, state: "IN_MATCH" }],
    });
    render(<RoomsApp />);
    await screen.findByRole("region", { name: "Trận đấu" });
    const socket = FakeSocket.last;
    const selecting = {
      status: "CREATED",
      selectUntil: new Date(Date.now() + 30000).toISOString(),
      startsAt: null,
      yourCharacter: null,
      yourLocked: false,
      yourStatus: "ANSWERING",
      yourCorrect: 0,
      yourStreak: 0,
      stunEndsAt: null,
      question: null,
      opponentCharacter: "yuna",
      opponentLocked: true,
      opponentStatus: "ANSWERING",
      opponentCorrect: 0,
    };
    socket.emit("BATTLE_STATE", selecting);

    expect(screen.getByRole("heading", { name: "Chọn nhân vật" })).toBeTruthy();
    expect(screen.getByText("Đối thủ: đã khóa Yuna")).toBeTruthy();
    const lockIn = screen.getByRole("button", { name: "LOCK IN" }) as HTMLButtonElement;
    expect(lockIn.disabled).toBe(true);

    fireEvent.click(screen.getByRole("button", { name: /Akira — Ice-Lightning Mage/ }));
    expect(JSON.parse(socket.sent[0])).toEqual({ type: "CHARACTER_PICK", characterId: "akira" });
    socket.emit("BATTLE_STATE", { ...selecting, yourCharacter: "akira" });
    expect(
      screen
        .getByRole("button", { name: /Akira — Ice-Lightning Mage/ })
        .getAttribute("aria-pressed"),
    ).toBe("true");
    fireEvent.click(screen.getByRole("button", { name: "LOCK IN" }));
    expect(JSON.parse(socket.sent[1])).toEqual({ type: "CHARACTER_LOCK", characterId: "akira" });

    socket.emit("BATTLE_STATE", { ...selecting, yourCharacter: "akira", yourLocked: true });
    expect(
      (screen.getByRole("button", { name: "Đã khóa, chờ đối thủ…" }) as HTMLButtonElement).disabled,
    ).toBe(true);
    expect(
      (screen.getByRole("button", { name: /Yuna — Frost Mage/ }) as HTMLButtonElement).disabled,
    ).toBe(true);

    socket.emit("BATTLE_STATE", {
      ...selecting,
      yourCharacter: "akira",
      yourLocked: true,
      startsAt: new Date(Date.now() + 3000).toISOString(),
    });
    expect(screen.getByRole("heading", { name: /Bắt đầu sau/ })).toBeTruthy();
  });
});
