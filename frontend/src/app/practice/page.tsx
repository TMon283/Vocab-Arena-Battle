import type { Metadata } from "next";
import PracticeApp from "@/features/practice/PracticeApp";

export const metadata: Metadata = { title: "Luyện tập — Vocab Arena" };

export default function PracticePage() {
  return (
    <main>
      <PracticeApp />
    </main>
  );
}
