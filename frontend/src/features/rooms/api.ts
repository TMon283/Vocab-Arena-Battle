// Private rooms API client. Contract: docs/api/ROOM_API.md
import { call } from "@/features/auth/api";
import type { Direction } from "@/features/practice/api";

export interface Player {
  nickname: string;
  avatarKey: string;
  ready: boolean;
}

export interface RoomView {
  code: string;
  state: "OPEN" | "FULL" | "IN_MATCH" | "AFTER_MATCH" | "CLOSED";
  you: "HOST" | "GUEST";
  host: Player;
  guest: Player | null;
  topic: string;
  level: string;
  direction: Direction;
  bothReady: boolean;
}

const MESSAGES: Record<number, string> = {
  400: "Chủ đề này chưa đủ từ để thi đấu. Hãy chọn chủ đề khác.",
  403: "Bạn không thể vào phòng này.",
  404: "Không tìm thấy phòng. Hãy kiểm tra lại mã phòng.",
  409: "Phòng đã đủ 2 người.",
  429: "Bạn đã nhập sai mã quá nhiều lần. Hãy thử lại sau 5 phút.",
};

export const roomsApi = {
  current: () => call<RoomView>("GET", "/api/v1/rooms/current", undefined, MESSAGES),
  create: (topic: string, level: string, direction: Direction) =>
    call<RoomView>("POST", "/api/v1/rooms", { topic, level, direction }, MESSAGES),
  join: (code: string) => call<RoomView>("POST", "/api/v1/rooms/join", { code }, MESSAGES),
  ready: (ready: boolean) =>
    call<RoomView>("POST", "/api/v1/rooms/current/ready", { ready }, MESSAGES),
  removeGuest: () => call<RoomView>("POST", "/api/v1/rooms/current/remove-guest", {}, MESSAGES),
  leave: () => call<void>("POST", "/api/v1/rooms/current/leave", {}, MESSAGES),
};
