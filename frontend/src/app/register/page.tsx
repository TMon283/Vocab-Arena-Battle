import type { Metadata } from "next";
import RegisterForm from "@/features/auth/RegisterForm";

export const metadata: Metadata = { title: "Tạo tài khoản — Vocab Arena" };

export default function Page() {
  return (
    <main>
      <RegisterForm />
    </main>
  );
}
