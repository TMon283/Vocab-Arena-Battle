// Battle state on the client. The server is the authority; this only mirrors its events. Contract: docs/api/BATTLE_API.md

export type Side = "YOU" | "OPPONENT";
export type Outcome = "CORRECT" | "WRONG" | "TIMEOUT";

export interface Option {
  id: string;
  text: string;
}

export interface QuestionView {
  number: number;
  prompt: string;
  options: Option[];
  deadline: string;
}

export interface PlayerStats {
  correct: number;
  wrong: number;
  timeout: number;
  longestStreak: number;
  completionTimeMs: number;
}

export interface ReviewItem {
  questionNumber: number;
  prompt: string;
  correctText: string;
  yourText: string | null;
  outcome: Outcome;
}

export interface ResultView {
  outcome: "WIN" | "LOSE" | "DRAW";
  you: PlayerStats;
  opponent: PlayerStats;
  review: ReviewItem[];
}

export interface BattleState {
  started: boolean;
  /** Character select is open until this time; then the server locks whatever is left. */
  selectUntil: string | null;
  /** Null while characters are being chosen; then the countdown to the first question. */
  startsAt: string | null;
  yourCharacter: string | null;
  yourLocked: boolean;
  opponentCharacter: string | null;
  opponentLocked: boolean;
  question: QuestionView | null;
  /** Set while our answer to the open question is on its way. */
  pending: boolean;
  feedback: { number: number; outcome: Outcome; correctText: string } | null;
  yourCorrect: number;
  streak: number;
  stunEndsAt: string | null;
  done: boolean;
  opponentQuestion: number;
  opponentCorrect: number;
  opponentStunned: boolean;
  opponentDone: boolean;
  /** Latest attack, for the effect line. `seq` changes on every attack so the same kind animates again. */
  attack: {
    side: Side;
    ultimate: boolean;
    characterId: string;
    skillId: string;
    seq: number;
  } | null;
  result: ResultView | null;
  /** serverTime − clientTime in ms, so countdowns follow the server clock. */
  offsetMs: number;
}

export interface Envelope {
  eventType: string;
  sequence: number;
  serverTimestamp: string;
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  payload: any;
}

export const EMPTY: BattleState = {
  started: false,
  selectUntil: null,
  startsAt: null,
  yourCharacter: null,
  yourLocked: false,
  opponentCharacter: null,
  opponentLocked: false,
  question: null,
  pending: false,
  feedback: null,
  yourCorrect: 0,
  streak: 0,
  stunEndsAt: null,
  done: false,
  opponentQuestion: 0,
  opponentCorrect: 0,
  opponentStunned: false,
  opponentDone: false,
  attack: null,
  result: null,
  offsetMs: 0,
};

/** Applies one server event. `receivedAt` is the client time it arrived (Date.now()). */
export function battleReducer(
  state: BattleState,
  event: Envelope,
  receivedAt: number,
): BattleState {
  const p = event.payload;
  const s = { ...state, offsetMs: Date.parse(event.serverTimestamp) - receivedAt };
  switch (event.eventType) {
    case "BATTLE_STATE":
      return {
        ...EMPTY,
        offsetMs: s.offsetMs,
        started: p.status === "IN_PROGRESS",
        selectUntil: p.selectUntil,
        startsAt: p.startsAt,
        yourCharacter: p.yourCharacter,
        yourLocked: p.yourLocked,
        opponentCharacter: p.opponentCharacter,
        opponentLocked: p.opponentLocked,
        question: p.question,
        yourCorrect: p.yourCorrect,
        streak: p.yourStreak,
        stunEndsAt: p.stunEndsAt,
        done: p.yourStatus === "WAITING_FOR_OPPONENT",
        opponentCorrect: p.opponentCorrect,
        opponentStunned: p.opponentStatus === "STUNNED",
        opponentDone: p.opponentStatus === "WAITING_FOR_OPPONENT",
      };
    case "BATTLE_STARTED":
      return { ...s, started: true };
    case "QUESTION_STARTED":
      return { ...s, question: p, pending: false, stunEndsAt: null };
    case "ANSWER_RESULT": {
      const correct = p.outcome === "CORRECT";
      const text = s.question?.options.find((o) => o.id === p.correctOptionId)?.text ?? "";
      return {
        ...s,
        question: null,
        pending: false,
        feedback: { number: p.questionNumber, outcome: p.outcome, correctText: text },
        yourCorrect: s.yourCorrect + (correct ? 1 : 0),
        streak: correct ? s.streak + 1 : 0,
      };
    }
    case "ANSWER_REJECTED":
      return { ...s, pending: false };
    case "PLAYER_PROGRESS_UPDATED":
      return { ...s, opponentQuestion: p.questionNumber, opponentCorrect: p.correctCount };
    case "BASIC_ATTACK_EVENT":
    case "ULTIMATE_ATTACK_EVENT": {
      const ultimate = event.eventType === "ULTIMATE_ATTACK_EVENT";
      return {
        ...s,
        streak: ultimate && p.side === "YOU" ? 0 : s.streak, // the server resets the combo after an Ultimate
        attack: {
          side: p.side,
          ultimate,
          characterId: p.characterId,
          skillId: p.skillId,
          seq: event.sequence,
        },
      };
    }
    case "PLAYER_STUN_STARTED":
      return p.side === "YOU" ? { ...s, stunEndsAt: p.endsAt } : { ...s, opponentStunned: true };
    case "PLAYER_STUN_ENDED":
      return p.side === "YOU" ? { ...s, stunEndsAt: null } : { ...s, opponentStunned: false };
    case "PLAYER_COMPLETED":
      return p.side === "YOU"
        ? { ...s, done: true, question: null, stunEndsAt: null }
        : { ...s, opponentDone: true, opponentStunned: false };
    case "BATTLE_RESULT":
      return { ...s, result: p };
    default:
      return state;
  }
}

/** Whole seconds left until `iso` on the server clock, never negative. */
export function secondsLeft(iso: string | null, now: number, offsetMs: number): number {
  if (!iso) return 0;
  return Math.max(0, Math.ceil((Date.parse(iso) - (now + offsetMs)) / 1000));
}
