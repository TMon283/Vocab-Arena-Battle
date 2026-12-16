# Vocab Arena v2.0-web — Thiết kế sửa tài liệu phân tích & thiết kế

| Trường | Giá trị |
|---|---|
| Ngày | 16/12/2026 |
| Chủ dự án | Hoàng Thái Minh |
| Trạng thái | Chờ duyệt |
| Repo | `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV` (repo = vault Obsidian, ADR-013) |
| Nguồn thay thế | `D:\Project\Vocab Arena Mobile App\docs` (spec mobile v2.0) → chỉ còn là **lưu trữ** |

Tài liệu này mô tả **việc sửa bộ tài liệu**, chưa phải code. Kết quả là bộ SAD + 2 GDD + ADR trong repo mô tả bản web v2.0. Code đi sau, theo kế hoạch riêng.

## 1. Lý do

Chủ dự án không đủ sức làm app Android (Flutter + Flame + APK) một mình (khoảng 6–8 giờ/ngày) trong thời gian MVP. Quay về web responsive (desktop + mobile browser) trên repo cũ, vốn đã chạy được 1v1 trọn vẹn (M0–M6: auth, Solo, phòng riêng, WebSocket + reconnect, battle UI, chọn nhân vật, Battle Domain có test). Các quyết định tốt của spec mobile v2.0 được chuyển vào repo thành ADR; phần gắn với mobile bị bỏ.

## 2. Mục tiêu, ngoài phạm vi, điều kiện thất bại

**Mục tiêu (MVP web)** = những gì repo đã có, cộng:
1. **2v2** — 20 câu/người, 4 người cùng bộ câu và thứ tự, mỗi người làm độc lập, điểm đội tối đa 40.
2. **Flashcard** — chỉ cho tài khoản đã đăng nhập, lưu trên server, lịch ôn `interval-v1`.
3. **Roster mới** (mục 5.4) và **hoạt ảnh sprite** Basic/Ultimate/stun bằng CSS.
4. Layout responsive: desktop và điện thoại.

**Ghi vào lộ trình sau MVP (SAD §16, không đặc tả chi tiết):** portal giáo viên + LLM tạo nội dung; tổ chức/trung tâm; lưu tiến độ khách + migration lên tài khoản; form báo cáo vi phạm; giáo viên/admin cấp lại mật khẩu.

**Bỏ hẳn (không ghi lộ trình):** Flutter, Flame, Drift/SQLite, APK, keystore, `/api/v1/app-version`, khoá màn dọc, xử lý app chạy nền, rung/haptic, chạy offline, iOS/Google Play.

**Thất bại dù vẫn "đúng chữ":**
- Luật cốt lõi bị đổi: 15/20 câu, 12 s, combo 3 → Ultimate thay Basic, sai/hết giờ → stun 3 s, server quyết định, không HP/KO, nhân vật không có chỉ số.
- 2v2 thành 20 câu cho cả đội.
- Còn hai nguồn chuẩn mâu thuẫn nhau (repo vs thư mục Mobile App).
- Tài liệu mô tả tính năng mà repo không có/không định làm, khiến Claude Code code lệch.

## 3. Ràng buộc

- Giữ nguyên stack repo (ADR-001, 016, 017): Next.js 16.5 + CSS Modules, Spring Boot (Gradle KTS) modular monolith, PostgreSQL + Flyway, WebSocket, 1 instance, không Redis. **Không thêm Phaser.**
- Giữ nguyên cách repo quản lý ADR: ADR cũ không xoá, chỉ đánh dấu Superseded; ADR mới đánh số tiếp từ **ADR-018**; mỗi ADR có Context · Options · Decision · Consequences · Status; front-matter Obsidian như các ADR hiện có.
- Migration DB thêm file mới (V5…), không sửa V1–V4.
- Không đụng 7 file đang sửa dở chưa commit trong repo.
- Mọi rule trong `CLAUDE.md` §3/§9 vẫn đứng (trừ những chỗ ADR mới sửa và chủ dự án đã duyệt ở mục 5).

## 4. Các phương án đã xét

**Vẽ trận đấu trên web**

| Phương án | Đánh đổi | Kết quả |
|---|---|---|
| **A. Một app Next.js, sprite sheet + CSS `steps()` / Web Animations API** | 1 codebase, 0 thư viện mới, responsive tự nhiên; VFX hạt phức tạp khó hơn | **Chủ dự án chọn** |
| B. Next.js + canvas (PixiJS/Phaser) cho màn trận | VFX mạnh; thêm thư viện, cầu nối React↔canvas, co giãn canvas tốn công | Bỏ |
| C. Tách app học sinh (Vite) khỏi portal (Next.js) | 2 frontend — đúng thứ cần cắt | Bỏ |

**Nguồn chuẩn tài liệu**

| Phương án | Kết quả |
|---|---|
| **Gộp vào repo** (SAD/GDD/ADR repo lên v2.0-web; Mobile App thành lưu trữ) | **Chủ dự án chọn** — 1 nguồn, khớp `CLAUDE.md` và vault |
| Sửa thư mục Mobile App thành spec web, repo chỉ chứa code | Bỏ — 2 nguồn cãi nhau |

**Phạm vi v2.0:** chủ dự án chọn bảng chia ở mục 2.

## 5. Quyết định đã chốt (của chủ dự án)

### 5.1 Nguồn chuẩn
Repo là nguồn chuẩn duy nhất. Thư mục Mobile App: thêm một dòng ở đầu `SPEC_README.md` "ARCHIVED 16/12/2026 — xem repo Vocab Arena Battle OV", không sửa gì khác. Folder `QA_Test` cũ đã xoá; bộ QA mới chủ dự án tự thêm sau.

### 5.2 Đăng nhập
Giữ nguyên ADR-002: login name + mật khẩu (không email) **và** Google sign-in (chỉ lưu `sub`). Khách luyện Solo không lưu gì; 1v1/2v2/Flashcard cần đăng nhập. ADR-MOB-018 (chỉ username, giáo viên cấp lại) **không** chuyển vào; phần "giáo viên cấp lại mật khẩu" vào lộ trình sau MVP.

### 5.3 Trận đấu
- 1v1: giữ nguyên GDD Battle v1.0 + ADR-003/004/010/011/012.
- 2v2: chuyển từ spec mobile, giữ nguyên luật — ADR-MOB-005 (chủ phòng chia đội, server ép 2/đội, tie-break đội = `max` completion time 2 thành viên, bằng nhau = hoà; mục tiêu đòn đánh xoay vòng, chỉ hiển thị), ADR-MOB-006 (20 câu/người, điểm đội ≤ 40), ADR-MOB-011 (mất kết nối: không xử thua, đồng hồ chạy tiếp; chủ phòng rời sảnh → chuyển quyền cho người vào sớm nhất), 12 s cố định.
- Mất kết nối 2v2 dùng **đúng chính sách 1v1** của ADR-003 (đồng hồ chạy tiếp, câu bỏ lỡ tự hết giờ, không xử thua) — MOB-011 trùng ý, không tạo luật thứ hai. Chủ phòng rời sảnh: theo ADR-004 (đã có chuyển quyền chủ).
- Chọn câu cho 2v2: **dùng lại cơ chế chọn câu hiện có của 1v1**, chỉ đổi số câu 15 → 20 (Claude chốt; ADR-MOB-015 phần seed/thiếu câu không chuyển riêng). 1v1 không đổi.
- ADR-MOB-012 trùng ý ADR-012 của repo → không chuyển.

### 5.4 Nhân vật (thay ADR-MOB-016 và ADR-MOB-019)

| `code` | Hệ/Title mới | Giới tính | Chiêu |
|---|---|---|---|
| `akira` | Ice-Lightning Mage | Nam | **mới** (5.4a) |
| `yuna` | Frost Mage | Nữ | giữ `frost_needle` / `crystal_blizzard` |
| `ren` | Flame Fighter | Nữ | nhận `blazing_slash` / `phoenix_burst` từ Akira |
| `sora` | Violet Butterfly Mage | Nữ | **mới** (5.4a) |

- ADR-MOB-016 (hướng art mobile) đã bị **xoá** theo yêu cầu chủ dự án 16/12/2026; ADR-016 của repo (persistence) không liên quan và giữ nguyên.
- ADR-MOB-019 (Yuna hệ Nguyệt) bị huỷ; Yuna quay lại đúng v1.0.
- Ảnh turnaround của 4 nhân vật (chủ dự án gửi 16/12/2026) là tham chiếu thiết kế; các model Blender đã làm **giữ nguyên**, không có điều khoản bắt sửa trang phục.
- Pipeline art: Blender (toon + viền) → render sprite sheet → atlas/strip PNG/WebP → CSS. Client map key → file qua manifest whitelist (FR-CHAR-007/008 giữ nguyên, có fallback).
- Nhân vật vẫn chỉ là hiển thị: không chỉ số, không lợi thế; hệ không có tương khắc.

### 5.5 Hiển thị trên web
- Desktop: arena bên cạnh khu câu hỏi; điện thoại: xếp dọc (arena trên, câu hỏi + 4 đáp án dưới). 2v2: 4 nhân vật thành 2 hàng/2 cột theo đội.
- Phím tắt 1–4 chọn đáp án trên desktop (bổ sung NFR-ACCESS-001).
- Chuyển tab/đóng tab = mất kết nối theo ADR-003/MOB-011; không có xử lý "app chạy nền".
- Reduced motion giữ nguyên (BR-017).

### 5.6 Flashcard
Chuyển ADR-MOB-004 (`interval-v1`: Again 10 phút; Hard ×1.2; Good 1 ngày rồi ×2.5; Easy 4 ngày rồi ×3.5; tối đa 365 ngày; lưu UTC; "đến hạn hôm nay" theo múi giờ trình duyệt), **bỏ** phần offline/2 thiết bị offline (vì lưu trên server). Học sinh **tự chọn chủ đề**; thẻ là các từ `PUBLISHED` của chủ đề đó trong kho từ vựng hiện có (`vocabulary_items`, ADR-005). Bộ "từ đã làm sai" không thuộc MVP.

## 6. Danh sách thay đổi tài liệu (cho người làm)

**Trong repo `docs/`:**

| File | Thay đổi |
|---|---|
| `SYSTEM_ANALYSIS_AND_DESIGN.md` | Lên v2.0: mục tiêu/non-goal mới (bỏ "2v2" khỏi non-goal), journey 2v2 + Flashcard, FR cho 2v2/Flashcard, roster mới ở §1/§5.4, data model (bảng 2v2, flashcard), §12 màn hình responsive + phím tắt, §16 lộ trình (thêm "sau MVP"), §18 trỏ ADR mới, change log |
| `VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md` | Đổi tên → `..._v2.0.md`; thêm chương 2v2; layout web; giữ nguyên toàn bộ luật 1v1 |
| `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` | Đổi tên → `..._v2.0.md`; §4 roster theo 5.4; §9 pipeline Blender → sprite → CSS; trình bày 2v2 (mục tiêu xoay vòng) |
| `adr/ADR-018` | Nguồn chuẩn: gộp spec mobile v2.0 vào repo, phạm vi MVP web (mục 2) |
| `adr/ADR-019` | 2v2 (gộp MOB-005, 006, 011 phần host-leave, 015) |
| `adr/ADR-020` | Roster & art (mục 5.4) — đổi hệ/title/chiêu Akira, Ren, Sora |
| `adr/ADR-021` | Flashcard scheduler `interval-v1` (mục 5.6) |
| `adr/ADR_INDEX.md` | Thêm 018–021 |
| `api/BATTLE_API.md` | Ghi rõ "sẽ đổi cho 2v2 / roster mới" + enum element mới; chi tiết payload để lúc code |

`api/ROOM_API.md` đang nằm trong 7 file sửa dở chưa commit (cùng `.env.example`, `WebSocketConfig.java`, `next.config.ts`, `RoomsApp.tsx`, `RoomsApp.test.tsx`, `docker-compose.yml`) → **không sửa trong đợt tài liệu này**; cập nhật ở giai đoạn code sau khi chủ dự án commit.
| `CLAUDE.md` (gốc repo), `.claude/rules/gameplay.md` | Đường dẫn GDD v2.0; §3 thêm 2v2 (20 câu/người, điểm đội ≤ 40, tie-break max); §4 roster mới |

Sửa GDD/ADR là thay đổi luật đã có ADR + chủ dự án duyệt → đúng quy định `CLAUDE.md` §2.

**Thay đổi DB/code đi kèm (ghi vào ADR-020, làm ở giai đoạn code):** migration `V5`: mở rộng CHECK `element`, cập nhật title/archetype/bio/element của Akira, Ren, Sora; chuyển 2 chiêu lửa sang `ren`; xoá `gale_dash`, `tempest_spiral`, `lumen_shot`, `stellar_nova`; thêm 4 chiêu mới. Phải sửa theo: `frontend/src/features/characters/api.ts` (enum + nhãn hệ), `RoomsApp.test.tsx`, `RoomApiIntegrationTest.java` (đang assert `stellar_nova`, `phoenix_burst` của Akira), `docs/api/BATTLE_API.md`.

**Thư mục Mobile App:** chỉ thêm dòng ARCHIVED (5.1).

## 7. Phần để người làm tự quyết (Claude đề xuất, chủ dự án xem lại khi đọc)

- **Mã hệ (enum `element`):** `ICE_LIGHTNING` (Akira), `ICE` (Yuna), `FIRE` (Ren), `VIOLET` (Sora).
- **Tên chiêu mới (tiếng Anh, theo phong cách v1.0):**
  - Akira — Basic **Thunder Shard** (`thunder_shard`), Ultimate **Glacial Storm** (`glacial_storm`).
  - Sora — Basic **Violet Flutter** (`violet_flutter`), Ultimate **Amethyst Swarm** (`amethyst_swarm`).
- **Archetype:** Akira `MAGE`, Ren `FIGHTER`, Sora `MAGE` (Yuna giữ `MAGE`).
- Chi tiết payload WebSocket cho 2v2 (mở rộng `Side` YOU/OPPONENT → theo player/team) quyết khi code, giữ ADR-011.
- Cấu trúc bảng flashcard và màn hình Flashcard cụ thể quyết khi viết kế hoạch code.
- Số trạng thái hoạt ảnh tối thiểu cho MVP: Idle, Basic, Ultimate, Stun, Hit (fallback cho phần thiếu).

## 8. Rủi ro mở

- **Trang phục so với lứa tuổi 10–18:** model giữ nguyên theo quyết định chủ dự án; `CLAUDE.md` §9, SAD BR-017, GDD Pillar D vẫn yêu cầu hình ảnh hợp lứa tuổi; người rà soát pháp lý (ADR-008) có thể yêu cầu sửa trước khi phát hành.
- **Nguồn gốc ảnh tham chiếu** (rủi ro ghi ở ADR-MOB-019 về ảnh AI từ stock) giữ trong danh sách rủi ro.
- **Khối lượng:** 2v2 cần mở rộng Battle Domain (hiện chỉ 1v1) và contract realtime — phần nặng nhất của MVP.
- ADR-006 (hosting) và ADR-008 (pháp lý) vẫn mở; không phát cho học sinh thật trước ADR-008.
