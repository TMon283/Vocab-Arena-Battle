import styles from "./page.module.css";

export default function Home() {
  return (
    <main className={styles.main}>
      <h1 className={styles.title}>Vocab Arena</h1>
      <p className={styles.tagline}>
        Đấu trường học từ vựng tiếng Anh: trả lời đúng để nhân vật của bạn tung chiêu.
      </p>
    </main>
  );
}
