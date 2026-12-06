import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import PracticeApp from "./PracticeApp";

const options = [
  { topic: "animals", level: "A1", wordCount: 20 },
  { topic: "food", level: "A2", wordCount: 24 },
];

const session = {
  sessionId: "s-1",
  direction: "EN_TO_VI",
  questions: [
    {
      number: 1,
      prompt: "cat",
      options: [
        { id: "q1-o1", text: "con chó" },
        { id: "q1-o2", text: "con mèo" },
        { id: "q1-o3", text: "con cá" },
        { id: "q1-o4", text: "con gà" },
      ],
    },
    {
      number: 2,
      prompt: "dog",
      options: [
        { id: "q2-o1", text: "con chó" },
        { id: "q2-o2", text: "con mèo" },
        { id: "q2-o3", text: "con cá" },
        { id: "q2-o4", text: "con gà" },
      ],
    },
  ],
};

function json(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status }));
}

let fetchMock: ReturnType<typeof vi.fn>;

beforeEach(() => {
  fetchMock = vi.fn((url: string, init?: RequestInit) => {
    if (url === "/api/v1/practice/options") return json(options);
    if (url === "/api/v1/practice/sessions") return json(session, 201);
    const answer = JSON.parse(String(init?.body));
    const correctOptionId = answer.questionNumber === 1 ? "q1-o2" : "q2-o1";
    return json({
      questionNumber: answer.questionNumber,
      selectedOptionId: answer.optionId,
      correct: answer.optionId === correctOptionId,
      correctOptionId,
    });
  });
  vi.stubGlobal("fetch", fetchMock);
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

async function startPractice() {
  render(<PracticeApp />);
  fireEvent.change(await screen.findByLabelText("Chủ đề và cấp độ"), {
    target: { value: "food|A2" },
  });
  fireEvent.click(screen.getByLabelText("Việt → Anh"));
  fireEvent.click(screen.getByRole("button", { name: "Bắt đầu luyện tập" }));
  await screen.findByRole("heading", { name: "cat" });
}

describe("Solo practice", () => {
  it("lists only the playable topics and starts a session with the chosen settings", async () => {
    await startPractice();

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/v1/practice/sessions",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ topic: "food", level: "A2", direction: "VI_TO_EN" }),
      }),
    );
    expect(screen.getByText("Câu 1/2")).toBeTruthy();
  });

  it("confirms a correct answer and then moves to the next question", async () => {
    await startPractice();

    fireEvent.click(screen.getByRole("button", { name: "con mèo" }));

    expect(await screen.findByText("Chính xác!")).toBeTruthy();
    fireEvent.click(screen.getByRole("button", { name: "Câu tiếp theo" }));
    expect(await screen.findByRole("heading", { name: "dog" })).toBeTruthy();
  });

  it("shows the right answer after a wrong one and locks the options", async () => {
    await startPractice();

    fireEvent.click(screen.getByRole("button", { name: "con chó" }));

    expect(await screen.findByText("Chưa đúng. Đáp án: con mèo")).toBeTruthy();
    expect((screen.getByRole("button", { name: "con cá" }) as HTMLButtonElement).disabled).toBe(
      true,
    );
  });

  it("ends with the score and the words to review", async () => {
    await startPractice();
    fireEvent.click(screen.getByRole("button", { name: "con chó" })); // wrong
    fireEvent.click(await screen.findByRole("button", { name: "Câu tiếp theo" }));
    fireEvent.click(await screen.findByRole("button", { name: "con chó" })); // right
    fireEvent.click(await screen.findByRole("button", { name: "Xem kết quả" }));

    expect(await screen.findByText("Bạn trả lời đúng 1/2 câu")).toBeTruthy();
    expect(screen.getByText("cat → con mèo")).toBeTruthy();
    expect(screen.queryByText(/dog →/)).toBeNull();
  });

  it("tells the player when the server cannot be reached", async () => {
    fetchMock.mockImplementation(() => Promise.reject(new TypeError("Failed to fetch")));
    render(<PracticeApp />);

    await waitFor(() =>
      expect(screen.getByRole("alert").textContent).toContain("Không kết nối được máy chủ"),
    );
  });
});
