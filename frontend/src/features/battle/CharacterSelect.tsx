import type { CSSProperties } from "react";
import { ELEMENTS, skillOf, type GameCharacter } from "@/features/characters/api";
import practice from "@/features/practice/practice.module.css";
import styles from "./battle.module.css";
import type { BattleState } from "./battle";

/** Character GDD v1.0 §7: pick a character, then LOCK IN. Characters change only how attacks look. */
export default function CharacterSelect({
  battle,
  characters,
  secondsLeft,
  onPick,
  onLock,
}: {
  battle: BattleState;
  characters: GameCharacter[];
  secondsLeft: number;
  onPick: (code: string) => void;
  onLock: (code: string) => void;
}) {
  const nameOf = (code: string | null) => characters.find((c) => c.code === code)?.displayName;
  const opponent = battle.opponentLocked
    ? `đã khóa ${nameOf(battle.opponentCharacter)}`
    : battle.opponentCharacter
      ? `đang xem ${nameOf(battle.opponentCharacter)}`
      : "đang chọn…";

  return (
    <section className={practice.panel} aria-label="Chọn nhân vật">
      <h1>Chọn nhân vật</h1>
      <p className={practice.progress}>
        Còn {secondsLeft} giây. Hết giờ, nhân vật bạn đang chọn sẽ được khóa tự động.
      </p>
      <div className={styles.cards}>
        {characters.map((c) => {
          const element = ELEMENTS[c.element];
          return (
            <button
              key={c.code}
              className={styles.card}
              style={{ "--element": element.color } as CSSProperties}
              aria-pressed={battle.yourCharacter === c.code}
              disabled={battle.yourLocked}
              onClick={() => onPick(c.code)}
            >
              <span className={styles.icon} aria-hidden="true">
                {element.icon}
              </span>
              <strong>
                {c.displayName} — {c.title}
              </strong>
              <p>Hệ {element.label}</p>
              <p>{c.shortBio}</p>
              <p>Đòn cơ bản: {skillOf(c, "BASIC")?.displayName}</p>
              <p>Chiêu cuối (3 câu đúng liên tiếp): {skillOf(c, "ULTIMATE")?.displayName}</p>
            </button>
          );
        })}
      </div>
      <p role="status" aria-live="polite" className={practice.feedback}>
        Đối thủ: {opponent}
      </p>
      <button
        className={practice.primary}
        disabled={!battle.yourCharacter || battle.yourLocked}
        onClick={() => battle.yourCharacter && onLock(battle.yourCharacter)}
      >
        {battle.yourLocked ? "Đã khóa, chờ đối thủ…" : "LOCK IN"}
      </button>
    </section>
  );
}
