"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import { AuthError, authApi } from "./api";
import AvatarPicker from "./AvatarPicker";
import styles from "./auth.module.css";
import { nicknameError } from "./rules";

export default function ProfileForm() {
  const router = useRouter();
  const [ready, setReady] = useState(false);
  const [nickname, setNickname] = useState("");
  const [avatar, setAvatar] = useState("avatar-1");
  const [hint, setHint] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    authApi
      .me()
      .then((me) => {
        if (!me) {
          router.replace("/login");
          return;
        }
        setNickname(me.nickname ?? "");
        setAvatar(me.avatarKey ?? "avatar-1");
        setReady(true);
      })
      .catch((err) => setError(err instanceof AuthError ? err.message : "Đã có lỗi xảy ra."));
  }, [router]);

  async function submit(e: FormEvent) {
    e.preventDefault();
    const problem = nicknameError(nickname);
    setHint(problem);
    if (problem) return;
    setBusy(true);
    setError("");
    try {
      await authApi.updateProfile(nickname.trim(), avatar);
      router.push("/");
    } catch (err) {
      setError(err instanceof AuthError ? err.message : "Đã có lỗi xảy ra. Hãy thử lại.");
      setBusy(false);
    }
  }

  if (!ready) {
    return error ? (
      <p role="alert" className={styles.error}>
        {error}
      </p>
    ) : null;
  }

  return (
    <form className={styles.panel} onSubmit={submit} noValidate>
      <h1>Hồ sơ người chơi</h1>
      {error && (
        <p role="alert" className={styles.error}>
          {error}
        </p>
      )}
      <label className={styles.field}>
        Biệt danh
        <input value={nickname} onChange={(e) => setNickname(e.target.value)} />
        {hint && <small className={styles.hint}>{hint}</small>}
      </label>
      <AvatarPicker value={avatar} onChange={setAvatar} />
      <button className={styles.primary} disabled={busy}>
        Lưu hồ sơ
      </button>
    </form>
  );
}
