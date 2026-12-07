import { describe, expect, it } from "vitest";
import { battleReducer, EMPTY, secondsLeft, type BattleState } from "./battle";

const T = "2026-12-07T10:00:00Z";
let seq = 0;
const ev = (eventType: string, payload: unknown, serverTimestamp = T) => ({
  eventType,
  payload,
  sequence: ++seq,
  serverTimestamp,
});
const play = (...events: ReturnType<typeof ev>[]) =>
  events.reduce<BattleState>((s, e) => battleReducer(s, e, Date.parse(T)), EMPTY);

const Q1 = {
  number: 1,
  prompt: "cat",
  options: [
    { id: "a", text: "con mèo" },
    { id: "b", text: "con chó" },
  ],
  deadline: "2026-12-07T10:00:12Z",
};

describe("battleReducer", () => {
  it("a correct answer scores, grows the combo and the third one fires the Ultimate", () => {
    let s = play(ev("BATTLE_STARTED", {}), ev("QUESTION_STARTED", Q1));
    for (let n = 1; n <= 3; n++) {
      s = battleReducer(
        s,
        ev("ANSWER_RESULT", { questionNumber: n, outcome: "CORRECT", correctOptionId: "a" }),
        0,
      );
      s = battleReducer(
        s,
        ev(n === 3 ? "ULTIMATE_ATTACK_EVENT" : "BASIC_ATTACK_EVENT", { side: "YOU" }),
        0,
      );
      s = battleReducer(s, ev("QUESTION_STARTED", { ...Q1, number: n + 1 }), 0);
    }
    expect(s.yourCorrect).toBe(3);
    expect(s.streak).toBe(0);
    expect(s.attack).toMatchObject({ side: "YOU", ultimate: true });
    expect(s.question?.number).toBe(4);
  });

  it("a wrong answer shows the right meaning, resets the combo and stuns until the next question", () => {
    const s = play(
      ev("QUESTION_STARTED", Q1),
      ev("ANSWER_RESULT", { questionNumber: 1, outcome: "WRONG", correctOptionId: "a" }),
      ev("PLAYER_STUN_STARTED", { side: "YOU", endsAt: "2026-12-07T10:00:03Z" }),
    );
    expect(s.feedback).toEqual({ number: 1, outcome: "WRONG", correctText: "con mèo" });
    expect(s.question).toBeNull();
    expect(s.stunEndsAt).toBe("2026-12-07T10:00:03Z");
    expect(battleReducer(s, ev("QUESTION_STARTED", { ...Q1, number: 2 }), 0).stunEndsAt).toBeNull();
  });

  it("tracks the opponent without ever seeing their questions", () => {
    const s = play(
      ev("PLAYER_PROGRESS_UPDATED", { side: "OPPONENT", questionNumber: 5, correctCount: 4 }),
      ev("PLAYER_STUN_STARTED", { side: "OPPONENT", endsAt: T }),
    );
    expect(s).toMatchObject({ opponentQuestion: 5, opponentCorrect: 4, opponentStunned: true });
  });

  it("a reconnect snapshot replaces everything", () => {
    const s = play(
      ev("ANSWER_RESULT", { questionNumber: 1, outcome: "CORRECT", correctOptionId: "a" }),
      ev("BATTLE_STATE", {
        status: "IN_PROGRESS",
        startsAt: T,
        yourStatus: "STUNNED",
        yourCorrect: 7,
        yourStreak: 0,
        stunEndsAt: "2026-12-07T10:00:02Z",
        question: null,
        opponentStatus: "WAITING_FOR_OPPONENT",
        opponentCorrect: 9,
      }),
    );
    expect(s).toMatchObject({
      started: true,
      yourCorrect: 7,
      feedback: null,
      stunEndsAt: "2026-12-07T10:00:02Z",
      opponentDone: true,
      opponentCorrect: 9,
    });
  });

  it("countdowns follow the server clock", () => {
    // The client clock is 5 s behind the server.
    const s = battleReducer(EMPTY, ev("BATTLE_STARTED", {}), Date.parse(T) - 5000);
    expect(secondsLeft("2026-12-07T10:00:12Z", Date.parse(T) - 5000, s.offsetMs)).toBe(12);
    expect(secondsLeft("2026-12-07T10:00:12Z", Date.parse(T) + 20000, s.offsetMs)).toBe(0);
  });
});
