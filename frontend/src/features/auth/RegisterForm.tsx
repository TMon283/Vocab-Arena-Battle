"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { AuthError, authApi } from "./api";
import AvatarPicker from "./AvatarPicker";
import styles from "./auth.module.css";
import { loginNameError, nicknameError, normaliseLoginName, passwordError } from "./rules";

export default function RegisterForm() {
  const router = useRouter();
  const [loginName, setLoginName] = useState("");
  const [password, setPassword] = useState("");
  const [nickname, setNickname] = useState("");
  const [avatar, setAvatar] = useState("avatar-1");
  const [errors, setErrors] = useState({ login: "", password: "", nickname: "" });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    const found = {
      login: loginNameError(loginName),
      password: passwordError(password),
      nickname: nicknameError(nickname),
    };
    setErrors(found);
    if (found.login || found.password || found.nickname) return;
    setBusy(true);
    setError("");
    try {
      await authApi.register(normaliseLoginName(loginName), password, nickname.trim(), avatar);
      router.push("/");
    } catch (err) {
      setError(err instanceof AuthError ? err.message : "Đã có lỗi xảy ra. Hãy thử lại.");
      setBusy(false);
    }
  }

  return (
    <form className={styles.panel} onSubmit={submit} noValidate>
      <h1>Tạo tài khoản</h1>
      <p className={styles.note}>
        Không cần email. Tên đăng nhập chỉ mình bạn biết; người chơi khác chỉ thấy biệt danh.
      </p>
      {error && (
        <p role="alert" className={styles.error}>
          {error}
        </p>
      )}
      <label className={styles.field}>
        Tên đăng nhập
        <input
          value={loginName}
          onChange={(e) => setLoginName(e.target.value)}
          autoComplete="username"
        />
        {errors.login && <small className={styles.hint}>{errors.login}</small>}
      </label>
      <label className={styles.field}>
        Mật khẩu
        <input
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete="new-password"
        />
        {errors.password && <small className={styles.hint}>{errors.password}</small>}
      </label>
      <label className={styles.field}>
        Biệt danh
        <input value={nickname} onChange={(e) => setNickname(e.target.value)} />
        {errors.nickname && <small className={styles.hint}>{errors.nickname}</small>}
      </label>
      <AvatarPicker value={avatar} onChange={setAvatar} />
      <button className={styles.primary} disabled={busy}>
        Tạo tài khoản
      </button>
      <p>
        Đã có tài khoản? <Link href="/login">Đăng nhập</Link>
      </p>
    </form>
  );
}
