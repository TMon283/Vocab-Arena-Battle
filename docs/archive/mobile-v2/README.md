---
type: archive-index
project: Vocab Arena
updated: 2026-12-16
---

# Lưu trữ spec mobile v2.0 — KHÔNG phải nguồn chuẩn

Ngày 16/12/2026 chủ dự án bỏ app Android (Flutter/Flame/APK) và quay lại web responsive trên repo này. Nguồn chuẩn là SAD, GDD và ADR trong `docs/` của repo, theo [[2026-12-16-web-v2-design]] (`docs/superpowers/specs/`). Thư mục này chỉ giữ những phần của spec mobile còn được dùng để viết lại tài liệu. Khi có mâu thuẫn, **repo thắng**; mọi chỗ nói Flutter, Flame, Drift, APK, offline, màn dọc đều bỏ.

## Tệp và dùng để làm gì

| Tệp | Dùng cho | Ghi chú |
|---|---|---|
| `GDD_BATTLE_SYSTEM.md` (v2.0) | Chương 2v2 → GDD Battle v2.0 của repo | Bỏ §6.4, §10, §11.4, §12.4 (mobile) |
| `GDD_CHARACTER_SYSTEM.md` (v2.2) | §9 pipeline asset, trình bày 2v2 | Roster §4 **đã lỗi thời** — xem roster mới bên dưới |
| `SYSTEM_SPECIFICATION_MOBILE_v2.0.md` | §9.2 luật 2v2, §10 Flashcard; §11 portal giáo viên (sau MVP) | Kiến trúc §7 bỏ |
| `adr/ADR-MOB-004` | → ADR-021 Flashcard `interval-v1` (bỏ phần offline) | MVP |
| `adr/ADR-MOB-005`, `006` | → ADR-019 2v2 | MVP |
| `adr/ADR-MOB-011` | Tham khảo — trùng ADR-003/004 của repo | |
| `adr/ADR-MOB-015` | Tham khảo — 2v2 dùng lại cơ chế chọn câu 1v1 | |
| `adr/ADR-MOB-017` | Luật nickname (chặn SĐT/email/URL); form báo cáo (sau MVP) | |
| `adr/ADR-MOB-003` | Lưu tiến độ khách + migration | Sau MVP |
| `adr/ADR-MOB-007`, `008`, `009` | Portal giáo viên, LLM, định dạng tài liệu | Sau MVP |
| `legal/*.md` | Đầu vào cho ADR-008 (pháp lý, cổng phát hành) | Chưa phải tư vấn pháp lý |
| `art/*.png` | Ảnh turnaround tham chiếu của 4 nhân vật (16/12/2026) | Model Blender đã làm giữ nguyên |

Không mang sang (đã thay thế hoặc huỷ): ADR-MOB-001/002/013/014 (stack, APK, deploy, màn dọc), 012 (trùng ADR-012), 016 (đã xoá), 018 (giữ ADR-002 của repo), 019 (Yuna Nguyệt — huỷ); DESIGN_MVP, roadmap, backlog, kế hoạch tuần 1, hướng dẫn Claude mobile; bộ QA cũ (đã xoá — QA mới viết sau).

## Quyết định chủ dự án ngày 16/12/2026

- **Nguồn chuẩn:** repo. **Đăng nhập:** giữ ADR-002 (login name + mật khẩu, Google sign-in chỉ lưu `sub`).
- **MVP web:** 1v1 hiện có + 2v2 (20 câu/người, điểm đội ≤ 40) + Flashcard cho tài khoản (học sinh tự chọn chủ đề) + hoạt ảnh sprite bằng CSS (không Phaser). Sau MVP: portal giáo viên + LLM, tổ chức, tiến độ khách, báo cáo, cấp lại mật khẩu.
- **Roster:**

| code | Hệ / title | Giới tính | Chiêu | Ảnh |
|---|---|---|---|---|
| `akira` | Ice-Lightning Mage | Nam | mới (đề xuất: Thunder Shard / Glacial Storm) | `art/akira_ice_lightning_mage.png` |
| `yuna` | Frost Mage | Nữ | Frost Needle / Crystal Blizzard (giữ) | `art/yuna_frost_mage.png` |
| `ren` | Flame Fighter | Nữ | Blazing Slash / Phoenix Burst (từ Akira) | `art/ren_flame_fighter.png` |
| `sora` | Violet Butterfly Mage | Nữ | mới (đề xuất: Violet Flutter / Amethyst Swarm) | `art/sora_violet_butterfly_mage.png` |

## Thông số model Blender đã chốt (chủ dự án)

- Pipeline: dựng hoàn toàn trong Blender từ ảnh turnaround (đã bỏ VRoid 13/12/2026); toon shading + viền Line Art; render ra sprite sheet; chi tiết mức sprite là đủ.
- Sora (14/12/2026): cao 1,55 m, 40k tam giác, A-pose, viền Line Art, tóc và mũ dựng riêng rồi gộp, texture mắt làm sau.
- Model "Yuna" bắt đầu 15/12/2026 (file ở `asset/characters/Yuna`): 1,60 m, 40k tam giác, A-pose, Line Art, shading 3 tông, đũa phép ngắn (≥ 24 cm) thay cho trượng; thứ tự: model + rig + animation, sau đó portrait và key art. *Lưu ý: model này dựng theo thiết kế phù thủy tím — theo roster mới thiết kế đó là Sora; cần xác nhận lại tên thư mục.*
- Trang phục giữ nguyên theo quyết định chủ dự án; yêu cầu "hình ảnh hợp lứa tuổi" của `CLAUDE.md` §9 / BR-017 vẫn còn, là rủi ro mở cho ADR-008.

## Việc tiếp theo

Lập kế hoạch sửa tài liệu theo [[2026-12-16-web-v2-design]] (SAD + 2 GDD lên v2.0, ADR-018..021, `CLAUDE.md`, migration V5), rồi viết bộ QA mới.
