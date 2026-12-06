import type { Metadata } from "next";
import LoginForm from "@/features/auth/LoginForm";

export const metadata: Metadata = { title: "Đăng nhập — Vocab Arena" };

export default function Page() {
  return (
    <main>
      <LoginForm />
    </main>
  );
}
