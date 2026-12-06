"use client";

import { useEffect, useState } from "react";
import {
  practiceApi,
  PracticeError,
  type AnswerResult,
  type Bucket,
  type Direction,
  type Session,
} from "./api";
import styles from "./practice.module.css";

const TOPIC_NAMES: Record<string, string> = { animals: "Động vật", food: "Đồ ăn" };
const DIRECTIONS: { value: Direction; label: string }[] = [
  { value: "EN_TO_VI", label: "Anh → Việt" },
  { value: "VI_TO_EN", label: "Việt → Anh" },
];

function message(e: unknown) {
  return e instanceof PracticeError ? e.message : "Đã có lỗi xảy ra. Hãy thử lại.";
}

export default function PracticeApp() {
  const [buckets, setBuckets] = useState<Bucket[]>([]);
  const [bucket, setBucket] = useState("");
  const [direction, setDirection] = useState<Direction>("EN_TO_VI");
  const [session, setSession] = useState<Session | null>(null);
  const [index, setIndex] = useState(0);
  const [results, setResults] = useState<AnswerResult[]>([]);
  const [finished, setFinished] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    practiceApi
      .options()
      .then((list) => {
        setBuckets(list);
        if (list.length > 0) setBucket(`${list[0].topic}|${list[0].level}`);
      })
      .catch((e) => setError(message(e)));
  }, []);

  async function start() {
    const [topic, level] = bucket.split("|");
    setBusy(true);
    setError("");
    try {
      setSession(await practiceApi.start(topic, level, direction));
      setIndex(0);
      setResults([]);
      setFinished(false);
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(false);
    }
  }

  async function choose(optionId: string) {
    if (!session) return;
    setBusy(true);
    setError("");
    try {
      const result = await practiceApi.answer(
        session.sessionId,
        session.questions[index].number,
        optionId,
      );
      setResults((r) => [...r, result]);
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(false);
    }
  }

  const errorBox = error ? (
    <p role="alert" className={styles.error}>
      {error}
    </p>
  ) : null;

  if (!session) {
    return (
      <section className={styles.panel}>
        <h1>Luyện tập</h1>
        {errorBox}
        <label className={styles.field}>
          Chủ đề và cấp độ
          <select
            value={bucket}
            onChange={(e) => setBucket(e.target.value)}
            disabled={!buckets.length}
          >
            {buckets.map((b) => (
              <option key={`${b.topic}|${b.level}`} value={`${b.topic}|${b.level}`}>
                {TOPIC_NAMES[b.topic] ?? b.topic} · {b.level} ({b.wordCount} từ)
              </option>
            ))}
          </select>
        </label>
        <fieldset className={styles.field}>
          <legend>Chiều dịch</legend>
          {DIRECTIONS.map((d) => (
            <label key={d.value} className={styles.radio}>
              <input
                type="radio"
                name="direction"
                value={d.value}
                checked={direction === d.value}
                onChange={() => setDirection(d.value)}
              />
              {d.label}
            </label>
          ))}
        </fieldset>
        <button className={styles.primary} onClick={start} disabled={!bucket || busy}>
          Bắt đầu luyện tập
        </button>
      </section>
    );
  }

  const total = session.questions.length;

  if (finished) {
    const missed = results.filter((r) => !r.correct);
    return (
      <section className={styles.panel}>
        <h1>Kết quả</h1>
        <p className={styles.score}>
          Bạn trả lời đúng {total - missed.length}/{total} câu
        </p>
        {missed.length === 0 ? (
          <p>Tuyệt vời! Bạn không sai câu nào.</p>
        ) : (
          <>
            <h2>Từ cần ôn lại</h2>
            <ul className={styles.review}>
              {missed.map((r) => {
                const q = session.questions[r.questionNumber - 1];
                const right = q.options.find((o) => o.id === r.correctOptionId)?.text;
                return <li key={r.questionNumber}>{`${q.prompt} → ${right}`}</li>;
              })}
            </ul>
          </>
        )}
        {errorBox}
        <div className={styles.actions}>
          <button className={styles.primary} onClick={start} disabled={busy}>
            Luyện lại
          </button>
          <button onClick={() => setSession(null)}>Chọn chủ đề khác</button>
        </div>
      </section>
    );
  }

  const question = session.questions[index];
  const result = results.find((r) => r.questionNumber === question.number);
  const correctText = question.options.find((o) => o.id === result?.correctOptionId)?.text;
  const last = index === total - 1;

  return (
    <section className={styles.panel}>
      <p className={styles.progress}>
        Câu {index + 1}/{total}
      </p>
      <h2 className={styles.prompt}>{question.prompt}</h2>
      <div className={styles.options}>
        {question.options.map((o) => {
          const state = !result
            ? ""
            : o.id === result.correctOptionId
              ? styles.right
              : o.id === result.selectedOptionId
                ? styles.wrong
                : "";
          return (
            <button
              key={o.id}
              className={`${styles.option} ${state}`}
              onClick={() => choose(o.id)}
              disabled={!!result || busy}
            >
              {o.text}
            </button>
          );
        })}
      </div>
      <p role="status" aria-live="polite" className={styles.feedback}>
        {result && (result.correct ? "Chính xác!" : `Chưa đúng. Đáp án: ${correctText}`)}
      </p>
      {errorBox}
      {result && (
        <button
          className={styles.primary}
          onClick={() => (last ? setFinished(true) : setIndex(index + 1))}
          autoFocus
        >
          {last ? "Xem kết quả" : "Câu tiếp theo"}
        </button>
      )}
    </section>
  );
}
