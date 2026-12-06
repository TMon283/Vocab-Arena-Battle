// Solo practice API client. Contract: docs/api/PRACTICE_API.md

export type Direction = "EN_TO_VI" | "VI_TO_EN";

export interface Bucket {
  topic: string;
  level: string;
  wordCount: number;
}

export interface Option {
  id: string;
  text: string;
}

export interface Question {
  number: number;
  prompt: string;
  options: Option[];
}

export interface Session {
  sessionId: string;
  direction: Direction;
  questions: Question[];
}

export interface AnswerResult {
  questionNumber: number;
  selectedOptionId: string;
  correct: boolean;
  correctOptionId: string;
}

/** Error with a message that is safe to show to a 10–18 year old player. */
export class PracticeError extends Error {}

const MESSAGES: Record<number, string> = {
  400: "Chưa tạo được bài luyện tập với lựa chọn này. Hãy chọn chủ đề khác.",
  404: "Phiên luyện tập đã hết hạn. Hãy bắt đầu lại.",
};

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  let res: Response;
  try {
    res = await fetch(url, init);
  } catch {
    throw new PracticeError("Không kết nối được máy chủ. Hãy thử lại sau.");
  }
  if (!res.ok) {
    throw new PracticeError(MESSAGES[res.status] ?? "Máy chủ đang gặp lỗi. Hãy thử lại sau.");
  }
  return (await res.json()) as T;
}

function postJson<T>(url: string, body: unknown): Promise<T> {
  return request<T>(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

export const practiceApi = {
  options: () => request<Bucket[]>("/api/v1/practice/options"),
  start: (topic: string, level: string, direction: Direction) =>
    postJson<Session>("/api/v1/practice/sessions", { topic, level, direction }),
  answer: (sessionId: string, questionNumber: number, optionId: string) =>
    postJson<AnswerResult>(`/api/v1/practice/sessions/${encodeURIComponent(sessionId)}/answers`, {
      questionNumber,
      optionId,
    }),
};
