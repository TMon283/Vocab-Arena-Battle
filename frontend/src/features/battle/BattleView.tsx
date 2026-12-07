"use client";

import { useEffect, useState } from "react";
import { ELEMENTS, type GameCharacter } from "@/features/characters/api";
import styles from "@/features/practice/practice.module.css";
import { secondsLeft, type BattleState } from "./battle";
import CharacterSelect from "./CharacterSelect";

const QUESTIONS = 15; // Battle GDD v1.0: every match has 15 questions

/** Re-renders every 250 ms so countdowns move. */
function useNow() {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 250);
    return () => clearInterval(timer);
  }, []);
  return now;
}

function attackLine(attack: BattleState["attack"], characters: GameCharacter[]) {
  if (!attack) return "";
  const who = attack.side === "YOU" ? "Bạn" : "Đối thủ";
  const character = characters.find((c) => c.code === attack.characterId);
  const skill = character?.skills.find((s) => s.code === attack.skillId);
  if (!character || !skill) {
    return attack.ultimate ? `🌟 ${who} tung chiêu cuối!` : `⚔️ ${who} tấn công!`; // catalog not loaded
  }
  const icon = ELEMENTS[character.element].icon;
  return `${icon} ${who} (${character.displayName}) tung ${attack.ultimate ? "chiêu cuối " : ""}${skill.displayName}!`;
}

// Placeholder presentation until characters and Phaser arrive (M6/M7): text instead of animations.
export default function BattleView({
  battle,
  characters,
  you,
  opponent,
  onAnswer,
  onPick,
  onLock,
}: {
  battle: BattleState;
  characters: GameCharacter[];
  you: string;
  opponent: string;
  onAnswer: (optionId: string) => void;
  onPick: (code: string) => void;
  onLock: (code: string) => void;
}) {
  const now = useNow();
  const left = (iso: string | null) => secondsLeft(iso, now, battle.offsetMs);
  if (!battle.startsAt && battle.selectUntil) {
    return (
      <CharacterSelect
        battle={battle}
        characters={characters}
        secondsLeft={left(battle.selectUntil)}
        onPick={onPick}
        onLock={onLock}
      />
    );
  }
  const q = battle.question;
  const opponentState = battle.opponentDone
    ? "đã xong"
    : battle.opponentStunned
      ? "đang bị choáng"
      : `câu ${Math.max(battle.opponentQuestion, 1)}/${QUESTIONS}`;

  return (
    <section className={styles.panel} aria-label="Trận đấu">
      <p className={styles.score}>
        {you}: {battle.yourCorrect} đúng · Combo {battle.streak}/3
      </p>
      <p className={styles.progress}>
        {opponent}: {battle.opponentCorrect} đúng · {opponentState}
      </p>
      <p role="status" aria-live="polite" className={styles.feedback}>
        {attackLine(battle.attack, characters)}
      </p>

      {!battle.started ? (
        <h2 className={styles.prompt}>Bắt đầu sau {left(battle.startsAt)}…</h2>
      ) : battle.done ? (
        <p className={styles.score}>Bạn đã xong {QUESTIONS} câu. Đang chờ đối thủ…</p>
      ) : battle.stunEndsAt ? (
        <p className={styles.score}>😵 Choáng! Câu tiếp theo sau {left(battle.stunEndsAt)} giây</p>
      ) : q ? (
        <>
          <p className={styles.progress}>
            Câu {q.number}/{QUESTIONS} · còn {left(q.deadline)} giây
          </p>
          <h2 className={styles.prompt}>{q.prompt}</h2>
          <div className={styles.options}>
            {q.options.map((o) => (
              <button
                key={o.id}
                className={styles.option}
                onClick={() => onAnswer(o.id)}
                disabled={battle.pending}
              >
                {o.text}
              </button>
            ))}
          </div>
        </>
      ) : (
        <p className={styles.progress}>Đang tải câu hỏi…</p>
      )}

      <p aria-live="polite" className={styles.feedback}>
        {battle.feedback &&
          (battle.feedback.outcome === "CORRECT"
            ? `Câu ${battle.feedback.number}: Chính xác!`
            : `Câu ${battle.feedback.number}: ${battle.feedback.outcome === "TIMEOUT" ? "Hết giờ" : "Chưa đúng"}. Đáp án: ${battle.feedback.correctText}`)}
      </p>
    </section>
  );
}
