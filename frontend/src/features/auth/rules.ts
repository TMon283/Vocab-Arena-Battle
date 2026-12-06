// Client-side copies of the backend AccountRules (ADR-002). The server still validates everything.

const LOGIN_NAME = /^[a-z0-9_]{3,20}$/;
const NICKNAME = /^[\p{L}\p{M}\p{N}_]+( [\p{L}\p{M}\p{N}_]+)*$/u;

export function normaliseLoginName(raw: string) {
  return raw.trim().toLowerCase();
}

export function loginNameError(raw: string) {
  return LOGIN_NAME.test(normaliseLoginName(raw))
    ? ""
    : "Tên đăng nhập gồm 3–20 ký tự: chữ a–z, số hoặc dấu _.";
}

export function passwordError(raw: string) {
  if (raw.length < 8) return "Mật khẩu cần ít nhất 8 ký tự.";
  if (new TextEncoder().encode(raw).length > 72) return "Mật khẩu quá dài.";
  return "";
}

export function nicknameError(raw: string) {
  const nick = raw.trim();
  const length = [...nick].length;
  return length >= 2 && length <= 16 && NICKNAME.test(nick)
    ? ""
    : "Biệt danh gồm 2–16 ký tự: chữ, số, dấu _ hoặc một dấu cách giữa các từ.";
}
