"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { AuthError, authApi } from "./api";
import styles from "./auth.module.css";

export default function LoginForm({
  googleEnabled = process.env.NEXT_PUBLIC_GOOGLE_SIGN_IN === "true",
}: {
  googleEnabled?: boolean;
}) {
  const router = useRouter();
  const [loginName, setLoginName] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await authApi.login(loginName.trim().toLowerCase(), password);
      router.push("/");
    } catch (err) {
      setError(err instanceof AuthError ? err.message : "Đã có lỗi xảy ra. Hãy thử lại.");
      setBusy(false);
    }
  }

  return (
    <form className={styles.panel} onSubmit={submit}>
      <h1>Đăng nhập</h1>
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
          required
        />
      </label>
      <label className={styles.field}>
        Mật khẩu
        <input
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete="current-password"
          required
        />
      </label>
      <button className={styles.primary} disabled={busy}>
        Đăng nhập
      </button>
      {googleEnabled && (
        // A full page navigation: the backend runs the Google OpenID Connect redirect flow.
        <a className={styles.secondary} href="/oauth2/authorization/google">
          Đăng nhập nhanh bằng Google
        </a>
      )}
      <p>
        Chưa có tài khoản? <Link href="/register">Tạo tài khoản</Link>
      </p>
    </form>
  );
}
