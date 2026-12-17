"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { authApi, AuthError } from "@/features/auth/api";
import { avatarOf } from "@/features/auth/avatars";
import { practiceApi, type Bucket, type Direction } from "@/features/practice/api";
import styles from "@/features/practice/practice.module.css";
import BattleView from "@/features/battle/BattleView";
import { charactersApi, type GameCharacter } from "@/features/characters/api";
import { battleReducer, EMPTY, type BattleState, type Envelope } from "@/features/battle/battle";
import ResultPanel from "@/features/battle/ResultPanel";
import { roomsApi, type Player, type RoomView } from "./api";

/** Realtime gateway (ADR-011). */
// Default: same origin as the page; Next.js forwards /ws to the backend (next.config.ts).
export const wsUrl = () =>
  process.env.NEXT_PUBLIC_WS_URL ??
  `${window.location.protocol === "https:" ? "wss" : "ws"}://${window.location.host}/ws`;
// shortcut: fixed 2 s reconnect delay, add backoff if many players reconnect at once.
export const RETRY_MS = 2000;

const TOPIC_NAMES: Record<string, string> = { animals: "Động vật", food: "Đồ ăn" };
const DIRECTION_NAMES: Record<Direction, string> = {
  EN_TO_VI: "Anh → Việt",
  VI_TO_EN: "Việt → Anh",
};

function message(e: unknown) {
  return e instanceof AuthError ? e.message : "Đã có lỗi xảy ra. Hãy thử lại.";
}

function PlayerCard({ label, player }: { label: string; player: Player | null }) {
  if (!player) return <li>{label}: đang chờ người chơi…</li>;
  const avatar = avatarOf(player.avatarKey);
  return (
    <li>
      {label}: <span aria-hidden="true">{avatar.icon}</span> {player.nickname} —{" "}
      {player.ready ? "Sẵn sàng" : "Chưa sẵn sàng"}
    </li>
  );
}

export default function RoomsApp() {
  const router = useRouter();
  const [loaded, setLoaded] = useState(false);
  const [room, setRoom] = useState<RoomView | null>(null);
  const [buckets, setBuckets] = useState<Bucket[]>([]);
  const [characters, setCharacters] = useState<GameCharacter[]>([]);
  const [bucket, setBucket] = useState("");
  const [direction, setDirection] = useState<Direction>("EN_TO_VI");
  const [code, setCode] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    (async () => {
      const me = await authApi.me();
      if (!me) return router.replace("/login");
      if (me.needsProfile) return router.replace("/profile");
      const [list, roster] = await Promise.all([practiceApi.options(), charactersApi.list()]);
      setCharacters(roster);
      setBuckets(list);
      if (list.length > 0) setBucket(`${list[0].topic}|${list[0].level}`);
      setRoom(await roomsApi.current().catch(() => null));
      setLoaded(true);
    })().catch((e) => setError(message(e)));
  }, [router]);

  const [battle, setBattle] = useState<BattleState>(EMPTY);
  const socketRef = useRef<WebSocket | null>(null);
  const busyRef = useRef(false);
  const inRoom = room !== null;
  useEffect(() => {
    if (!inRoom) return;
    let socket: WebSocket;
    let retry: ReturnType<typeof setTimeout>;
    let stopped = false;
    const connect = () => {
      socket = new WebSocket(wsUrl());
      socketRef.current = socket;
      socket.onmessage = (message) => {
        const event = JSON.parse(String(message.data)) as Envelope;
        if (!event.eventType.startsWith("ROOM_")) {
          setBattle((b) => battleReducer(b, event, Date.now()));
        } else if (event.eventType === "ROOM_UPDATED") {
          setRoom(event.payload);
        } else if (event.eventType === "ROOM_LEFT" && !busyRef.current) {
          // Our own leave is answered by the REST call; this one came from the host or a timeout.
          setRoom(null);
          setError("Bạn không còn ở trong phòng.");
        }
      };
      // The server sends the current state on every connect, so a reconnect also resyncs.
      socket.onclose = () => {
        if (!stopped) retry = setTimeout(connect, RETRY_MS);
      };
    };
    connect();
    return () => {
      stopped = true;
      clearTimeout(retry);
      socket.close();
    };
  }, [inRoom]);

  function send(command: object) {
    socketRef.current?.send(JSON.stringify(command));
  }

  function answer(optionId: string) {
    const question = battle.question;
    if (!question || battle.pending) return;
    setBattle((b) => ({ ...b, pending: true }));
    send({
      type: "BATTLE_ANSWER_SUBMIT",
      requestId: crypto.randomUUID(), // a resend after a network hiccup is never scored twice
      questionNumber: question.number,
      optionId,
    });
  }

  async function act(action: () => Promise<RoomView | void>) {
    setBusy(true);
    busyRef.current = true;
    setError("");
    try {
      setRoom((await action()) ?? null);
    } catch (e) {
      setError(message(e));
    } finally {
      busyRef.current = false;
      setBusy(false);
    }
  }

  const errorBox = error ? (
    <p role="alert" className={styles.error}>
      {error}
    </p>
  ) : null;

  if (room) {
    const host = room.you === "HOST";
    const meReady = (host ? room.host : room.guest)?.ready ?? false;
    const opponentName = (host ? room.guest : room.host)?.nickname ?? "Đối thủ";
    if (room.state === "IN_MATCH") {
      return (
        <BattleView
          battle={battle}
          characters={characters}
          onPick={(characterId) => send({ type: "CHARACTER_PICK", characterId })}
          onLock={(characterId) => send({ type: "CHARACTER_LOCK", characterId })}
          you={(host ? room.host : room.guest)?.nickname ?? "Bạn"}
          opponent={opponentName}
          onAnswer={answer}
        />
      );
    }
    const afterMatch = room.state === "AFTER_MATCH";
    return (
      <section className={styles.panel}>
        <h1>Phòng {room.code}</h1>
        {errorBox}
        {afterMatch && battle.result && (
          <ResultPanel result={battle.result} opponent={opponentName} />
        )}
        <p>
          {TOPIC_NAMES[room.topic] ?? room.topic} · {room.level} · {DIRECTION_NAMES[room.direction]}
        </p>
        <ul>
          <PlayerCard label="Chủ phòng" player={room.host} />
          <PlayerCard label="Khách" player={room.guest} />
        </ul>
        <button
          className={styles.primary}
          onClick={() => act(() => roomsApi.ready(!meReady))}
          disabled={busy || !room.guest}
        >
          {meReady ? "Hủy sẵn sàng" : afterMatch ? "Đấu lại" : "Sẵn sàng"}
        </button>
        {host && room.guest && (
          <button onClick={() => act(roomsApi.removeGuest)} disabled={busy}>
            Mời khách ra
          </button>
        )}
        <button onClick={() => act(roomsApi.leave)} disabled={busy}>
          Rời phòng
        </button>
      </section>
    );
  }

  if (!loaded) return <section className={styles.panel}>{errorBox ?? <p>Đang tải…</p>}</section>;

  return (
    <section className={styles.panel}>
      <h1>Phòng riêng</h1>
      {errorBox}
      <h2>Tạo phòng</h2>
      <label className={styles.field}>
        Chủ đề và cấp độ
        <select
          value={bucket}
          onChange={(e) => setBucket(e.target.value)}
          disabled={!buckets.length}
        >
          {buckets.map((b) => (
            <option key={`${b.topic}|${b.level}`} value={`${b.topic}|${b.level}`}>
              {TOPIC_NAMES[b.topic] ?? b.topic} · {b.level}
            </option>
          ))}
        </select>
      </label>
      <fieldset className={styles.field}>
        <legend>Chiều dịch</legend>
        {(Object.keys(DIRECTION_NAMES) as Direction[]).map((d) => (
          <label key={d} className={styles.radio}>
            <input
              type="radio"
              name="direction"
              value={d}
              checked={direction === d}
              onChange={() => setDirection(d)}
            />
            {DIRECTION_NAMES[d]}
          </label>
        ))}
      </fieldset>
      <button
        className={styles.primary}
        onClick={() => {
          const [topic, level] = bucket.split("|");
          act(() => roomsApi.create(topic, level, direction));
        }}
        disabled={!bucket || busy}
      >
        Tạo phòng
      </button>
      <h2>Vào phòng</h2>
      <label className={styles.field}>
        Mã phòng
        <input value={code} onChange={(e) => setCode(e.target.value)} maxLength={10} />
      </label>
      <button onClick={() => act(() => roomsApi.join(code))} disabled={!code.trim() || busy}>
        Vào phòng
      </button>
    </section>
  );
}
