import type { Metadata } from "next";
import AccountBar from "@/features/auth/AccountBar";
import "./globals.css";

export const metadata: Metadata = {
  title: "Vocab Arena",
  description: "Học từ vựng tiếng Anh qua các trận đấu 1v1 phong cách anime.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="vi">
      <body>
        <AccountBar />
        {children}
      </body>
    </html>
  );
}
