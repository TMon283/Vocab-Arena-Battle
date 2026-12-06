import { AVATARS } from "./avatars";
import styles from "./auth.module.css";

export default function AvatarPicker({
  value,
  onChange,
}: {
  value: string;
  onChange: (key: string) => void;
}) {
  return (
    <fieldset className={styles.avatars}>
      <legend>Ảnh đại diện</legend>
      {AVATARS.map((a, i) => (
        <label key={a.key} className={styles.avatar} style={{ background: a.color }}>
          <input
            type="radio"
            name="avatar"
            value={a.key}
            checked={value === a.key}
            onChange={() => onChange(a.key)}
            aria-label={`Ảnh đại diện ${i + 1}`}
          />
          <span aria-hidden="true">{a.icon}</span>
        </label>
      ))}
    </fieldset>
  );
}
