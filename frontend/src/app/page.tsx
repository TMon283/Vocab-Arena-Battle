import Link from "next/link";
import styles from "./page.module.css";

export default function Home() {
  return (
    <main className={styles.main}>
      <h1 className={styles.title}>Vocab Arena</h1>
      <p className={styles.tagline}>
        Đấu trường học từ vựng tiếng Anh: trả lời đúng để nhân vật của bạn tung chiêu.
      </p>
      <Link className={styles.cta} href="/practice">
        Luyện tập một mình
      </Link>
      <Link className={styles.cta} href="/rooms">
        Phòng riêng (1v1)
      </Link>
    </main>
  );
}
