import type { Metadata } from "next";
import RoomsApp from "@/features/rooms/RoomsApp";

export const metadata: Metadata = { title: "Phòng riêng — Vocab Arena" };

export default function RoomsPage() {
  return (
    <main>
      <RoomsApp />
    </main>
  );
}
