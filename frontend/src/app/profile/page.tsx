import type { Metadata } from "next";
import ProfileForm from "@/features/auth/ProfileForm";

export const metadata: Metadata = { title: "Hồ sơ — Vocab Arena" };

export default function Page() {
  return (
    <main>
      <ProfileForm />
    </main>
  );
}
