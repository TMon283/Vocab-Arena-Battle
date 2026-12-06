"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { authApi, type Me } from "./api";
import { avatarOf } from "./avatars";
import styles from "./auth.module.css";

export default function AccountBar() {
  // undefined = still loading, null = guest
  const [me, setMe] = useState<Me | null | undefined>(undefined);

  useEffect(() => {
    authApi
      .me()
      .then(setMe)
      .catch(() => setMe(null));
  }, []);

  async function logout() {
    try {
      await authApi.logout();
    } finally {
      setMe(null);
    }
  }

  if (me === undefined) return <nav className={styles.bar} aria-label="Tài khoản" />;

  return (
    <nav className={styles.bar} aria-label="Tài khoản">
      {me === null ? (
        <Link href="/login">Đăng nhập</Link>
      ) : me.needsProfile ? (
        <Link href="/profile">Hoàn tất hồ sơ</Link>
      ) : (
        <>
          <span
            className={styles.badge}
            style={{ background: avatarOf(me.avatarKey).color }}
            aria-hidden="true"
          >
            {avatarOf(me.avatarKey).icon}
          </span>
          <Link href="/profile">{`Xin chào, ${me.nickname}`}</Link>
          <button className={styles.link} onClick={logout}>
            Đăng xuất
          </button>
        </>
      )}
    </nav>
  );
}
