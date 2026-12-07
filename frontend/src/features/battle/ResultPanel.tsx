import styles from "@/features/practice/practice.module.css";
import type { PlayerStats, ResultView } from "./battle";

const HEADINGS = { WIN: "🏆 Chiến thắng!", LOSE: "Thua rồi, lần sau cố lên!", DRAW: "🤝 Hòa!" };

const ROWS: [string, (p: PlayerStats) => string | number][] = [
  ["Câu đúng", (p) => p.correct],
  ["Câu sai", (p) => p.wrong],
  ["Hết giờ", (p) => p.timeout],
  ["Combo dài nhất", (p) => p.longestStreak],
  ["Thời gian hoàn thành", (p) => `${(p.completionTimeMs / 1000).toFixed(1)} giây`],
];

/** Result screen (GDD Battle §6.3). The review lists only this player's own mistakes, never the opponent's. */
export default function ResultPanel({
  result,
  opponent,
}: {
  result: ResultView;
  opponent: string;
}) {
  return (
    <>
      <h2 className={styles.score}>{HEADINGS[result.outcome]}</h2>
      <table>
        <thead>
          <tr>
            <th scope="col"></th>
            <th scope="col">Bạn</th>
            <th scope="col">{opponent}</th>
          </tr>
        </thead>
        <tbody>
          {ROWS.map(([label, value]) => (
            <tr key={label}>
              <th scope="row">{label}</th>
              <td>{value(result.you)}</td>
              <td>{value(result.opponent)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {result.review.length === 0 ? (
        <p>Tuyệt vời! Bạn không sai câu nào.</p>
      ) : (
        <>
          <h3>Từ cần ôn lại</h3>
          <ul className={styles.review}>
            {result.review.map((r) => (
              <li key={r.questionNumber}>
                {r.prompt} → {r.correctText}
                {r.yourText ? ` (bạn chọn: ${r.yourText})` : " (hết giờ)"}
              </li>
            ))}
          </ul>
        </>
      )}
    </>
  );
}
