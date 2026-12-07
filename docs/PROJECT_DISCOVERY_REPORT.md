---
type: report
project: Vocab Arena
phase: Phase 0 — Project Discovery & Architecture Review
version: 2.1
status: Approved 2026-12-06 — M0 gần xong, M1a đã tạo file, M2 chờ môi trường chạy test
date: 2026-12-06
source: repo/docs/PROJECT_DISCOVERY_REPORT.md
---

# PROJECT DISCOVERY REPORT — Vocab Arena (v2.1)

> **Giai đoạn:** Phase 0 — Discovery & Architecture Review (SAD §16).
> **Character System:** chỉ dùng v1.0 (Akira, Yuna, Ren, Sora). File v1.1 Anime Crossover không tồn tại trong repo.
> **v2.1:** báo cáo đã được duyệt. Code mới chỉ có khung backend M1a (chưa build). Chưa có code logic trận đấu.

## Change log

| Version | Date | Change |
|---|---|---|
| 1.0 | 2026-12-06 | Báo cáo khảo sát ban đầu |
| 2.0 | 2026-12-06 | Ghi nhận quyết định của owner (vault, stack, Gradle KTS, repo `C:\Projects\VocabArena`, ADR-012 phương án A, M2 trước M3, chính sách plugin); tạo ADR; cập nhật SAD v1.1; sửa MOC; điều chỉnh roadmap |
| 2.1 | 2026-12-06 | Owner duyệt báo cáo và ADR-010; **ADR-013 sửa đổi: repo = thư mục Vault**; có kết quả kiểm tra môi trường; `git init` (chưa commit); tạo `.gitignore`, `.gitattributes`, khung backend M1a; SAD v1.2 |
| 2.1 (bổ sung) | 2026-12-07 | Audit và sửa Obsidian Vault: thêm dòng Excluded files ở §6; link CONTENT_GUIDE dùng đường dẫn đầy đủ |

---

## 0. Tóm tắt điều hành

1. **Hiện trạng:** chưa có code. Vault `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV` chứa `CLAUDE.md`, 3 tài liệu thiết kế, rules, 1 skill nội bộ và template Obsidian. Lúc khảo sát, thư mục này chưa dùng Git (đã `git init` ở v2.1).
2. **Đã chốt (ADR-001, ADR-012 → 015):**
   - Stack: Next.js + TypeScript · Phaser 3 · Spring Boot (**Gradle Kotlin DSL**) · PostgreSQL · WebSocket · Redis chỉ thêm khi thực sự cần.
   - Repo Git = chính thư mục Vault (ADR-013 sửa đổi, thay cho phương án `C:\Projects\VocabArena`).
   - Completion Time dừng ở câu 15, không cộng thêm stun (phương án A).
   - Làm M2 (Battle Domain thuần + TDD) trước M3 (Vocabulary).
3. **Tài liệu đã cập nhật:** SAD v1.0 → **v1.2** (không đổi luật chơi nào). Tạo `docs/adr/` gồm 7 ADR và `ADR_INDEX`. MOC đã được sửa: toàn bộ link trỏ tới note có thật. ⚠️ `.claude/project.local.md` **chưa điền**: công cụ của Claude không được phép ghi vào `.claude/`, owner cần sửa tay.
4. **Cập nhật v2.1:** báo cáo và ADR-010 đã được duyệt. Repo Git đặt **ngay trong thư mục Vault** (ADR-013 sửa đổi). Môi trường Windows đạt yêu cầu cho M1a và M2 (§2.3). Đã chạy `git init`; khung backend M1a đã có file.
   **Còn chặn M2:** phiên Claude cloud không truy cập được Maven Central nên **không tự chạy test được** (§2.4).

---

## 1. Current Architecture

Chưa có kiến trúc thực thi. Kiến trúc mục tiêu là SAD v1.2 §7 cộng với §9 của báo cáo này.

| Lớp | Thực tế | Đã chốt |
|---|---|---|
| Frontend | ❌ | Next.js + TypeScript |
| Battle renderer | ❌ | Phaser 3, chỉ chạy phía client |
| Backend | 🟡 khung M1a (chưa build) | Spring Boot modular monolith, Gradle Kotlin DSL |
| Database | ❌ | PostgreSQL |
| Realtime | ❌ | WebSocket (contract: ADR-011, đang đề xuất) |
| Redis | ❌ | Không dùng cho tới khi có ADR mới |
| Asset nhân vật | ❌ chưa có asset nào | Pipeline chốt ở M7.1 |
| CI/CD, Git | 🟡 `git init` xong, chưa commit; chưa có CI | Git tại thư mục Vault (ADR-013 sửa đổi) |

---

## 2. Technology Stack

### 2.1. Stack đã chốt — ADR-001 (Accepted)

| Thành phần | Lựa chọn |
|---|---|
| Frontend | Next.js + TypeScript |
| 2D battle | Phaser 3 |
| Backend | Java Spring Boot, `build.gradle.kts` |
| Database | PostgreSQL (migration: đề xuất Flyway, chốt ở M1) |
| Realtime | WebSocket |
| Redis | Chỉ thêm khi cần (ví dụ chạy nhiều instance) và phải có ADR |

### 2.2. Dependency trong repo

v2.1: `backend/build.gradle.kts` dùng plugin Spring Boot 4.1.0, `spring-boot-starter`, `spring-boot-starter-test`, `junit-platform-launcher`; Gradle Wrapper 8.14.3. Chưa có `package.json`, migration hay `.env.example`.

### 2.3. Môi trường máy Windows — ✅ đã kiểm tra (2026-12-06)

| Công cụ | Kết quả | Yêu cầu | Đánh giá | Bắt buộc ở |
|---|---|---|---|---|
| JDK | Oracle **21.0.10 LTS** (`java` + `javac`) | JDK 21 | ✅ | M1a/M2 |
| Gradle | không cài global | Không cần, dùng `gradlew` (8.14.3) | ✅ | M1a |
| Git | **2.47.1** | 2.x | ✅ | M0 |
| Node.js | **v22.18.0** | 20 hoặc 22 LTS | ✅ | M1b |
| npm | ⚠️ PowerShell chặn `npm.ps1` (Execution Policy) | Chạy được | ⚠️ cần xử lý trước M1b | M1b |
| Docker | **29.6.1** | Docker Desktop | ✅ (chạy PostgreSQL bằng container) | M3 |
| psql | không có | Không bắt buộc | ✅ dùng Postgres trong Docker | M3 |

**Cách xử lý npm (chọn 1, trước M1b):**
- Không đổi cấu hình: gọi `npm.cmd -v` thay cho `npm -v`, hoặc dùng Command Prompt hay terminal của IDE.
- Cho phép script đã ký và script cục bộ của tài khoản hiện tại: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`. Đây là thay đổi bảo mật trên máy bạn, nên bạn tự quyết định.

### 2.4. Môi trường chạy test của Claude — ⛔ đang chặn M2

| Môi trường | JDK | Mạng tới Maven Central / Gradle | Chạy được `gradlew test`? |
|---|---|---|---|
| Shell gắn thư mục (máy ảo Linux) | 11 | ❌ không có mạng | ❌ |
| Shell cloud của Claude | 21 + Gradle 8.14.3 | ❌ proxy trả 403 cho `repo.maven.apache.org`, `plugins.gradle.org`, `services.gradle.org` | ❌ |
| Máy Windows của owner | 21 | ✅ | ✅ |

TDD cần chạy test liên tục (đỏ → xanh). Hai cách:
- **A (khuyến nghị):** owner cho phép 3 domain trên tại claude.ai → Settings → Capabilities (mục domain được phép truy cập). Claude tự chạy test sau mỗi bước.
- **B:** Claude viết test và code; owner chạy `.\gradlew.bat test` trong `backend\` ở mỗi checkpoint rồi dán kết quả. Cách này chậm hơn, và Claude sẽ không khẳng định test xanh khi chưa thấy kết quả.

---

## 3. Repository Analysis

### 3.1. Vault hiện tại (giữ nguyên cấu trúc)

```text
D:\Project\Vocab Arena Battle\Vocab Arena Battle OV\     ← Obsidian Vault chính (đã xác nhận)
├── .claude\  (project.local.md — ⚠️ chưa điền, owner sửa tay; rules\, skills\obsidian-vault-sync\, settings.json)
├── .obsidian\                                           ← không chỉnh sửa
├── CLAUDE.md, README.md
├── docs\
│   ├── SYSTEM_ANALYSIS_AND_DESIGN.md          (v1.2)
│   ├── VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md  (không đổi)
│   ├── VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md (không đổi)
│   ├── PROJECT_DISCOVERY_REPORT.md            (báo cáo này)
│   └── adr\  ADR_INDEX, ADR-001, 010, 011, 012, 013, 014, 015   ← MỚI
└── obsidian-template\
    ├── 00 - MOC - Vocab Arena.md              (đã sửa link, giữ nguyên vị trí)
    ├── CLAUDE_OBSIDIAN_WORKFLOW.md, VAULT_STRUCTURE.md
```

### 3.2. Repository code (ADR-013 sửa đổi: repo = thư mục Vault)

```text
D:\Project\Vocab Arena Battle\Vocab Arena Battle OV\   ← Vault + Git repo (nhánh main)
├── backend\        Spring Boot, build.gradle.kts, settings.gradle.kts, gradlew
├── frontend\       Next.js + TS + Phaser 3              (M1b)
├── contracts\      JSON Schema REST/WS → sinh TS types   (M4, theo ADR-011)
├── docs\           một bản duy nhất (vừa là tài liệu repo vừa là note Vault)
├── infra\docker-compose.yml   PostgreSQL                 (M3)
├── CLAUDE.md, .claude\  (project.local.md bị git-ignore)
├── .obsidian\    (bị git-ignore)
├── .gitignore, .editorconfig, .env.example
└── .github\workflows\         CI                         (M1b)
```

### 3.3. Tình trạng các vấn đề đã nêu ở v1.0

| # | Vấn đề | Trạng thái |
|---|---|---|
| R1 | Chưa có Git | ✅ Đã `git init -b main` tại thư mục Vault. Đã xem trước danh sách file sẽ được theo dõi, không có bí mật. ⏳ Commit đầu tiên do owner thực hiện trên Windows (cần tên và email Git của owner) |
| R2 | Path có dấu cách | ⚠️ Chấp nhận theo quyết định của owner (ADR-013 sửa đổi). Luôn đặt path trong ngoặc kép; nếu công cụ nào lỗi vì dấu cách thì cân nhắc tạo junction/symlink không dấu cách |
| R3 | `project.local.md` rỗng | ⚠️ Chưa sửa: Claude không được phép ghi vào `.claude/`. Owner cần sửa tay: `OBSIDIAN_VAULT_PATH` = `PROJECT_ROOT` = path thư mục Vault |
| R4 | `.obsidian/` có nguy cơ bị commit | ✅ `.gitignore` chặn `.obsidian/`; đã xác minh bằng `git status --ignored` |
| R5 | `settings.json` chỉ cho đọc | Giữ nguyên |

---

## 4. Documentation Analysis

### 4.1. Thay đổi tài liệu trong v2.0

| File | Thay đổi | Luật chơi bị đổi? |
|---|---|---|
| `SYSTEM_ANALYSIS_AND_DESIGN.md` | v1.1: thêm change log; trạng thái stack = Accepted; thêm Gradle KTS; bố cục repo/vault (ADR-013); BR-012 và §2.4 làm rõ completion time (ADR-012); pseudocode §9.3 xử lý câu 15; ghi chú thứ tự Phase (ADR-014); §18 thêm trạng thái ADR | **Không** |
| GDD Battle v1.0 | Không chỉnh sửa. ADR-012 chỉ làm rõ cách hiểu §6.2 | Không |
| GDD Character v1.0 | Không chỉnh sửa | Không |
| `docs/adr/*` | Tạo mới 7 ADR và index | — |
| MOC | Sửa 10 link gãy, thêm ADR và nhật ký đồng bộ | — |

### 4.2. Các điểm lệch D1–D12 — trạng thái

| # | Vấn đề | Trạng thái |
|---|---|---|
| D1–D3 | Schema event, tên lệnh, tên bảng `match_*` | 🟡 Gộp vào **ADR-011** (Proposed), cần chốt trước M4 |
| D4–D5 | Completion time ở câu 15 và khi timeout | ✅ **ADR-012 Accepted** (phương án A) |
| D6 | Thời điểm bắt đầu timer | ✅ **ADR-010 Accepted**: tính riêng cho từng người, deadline = thời điểm server mở câu + 12 000 ms |
| D7 | Chiều dịch Mixed | ⏳ ADR-009, chốt ở M3 |
| D8 | `optionId` ổn định khi xáo trộn phương án | Đưa vào thiết kế M2 (mock data) và M3 |
| D9 | Hiện đáp án sau câu sai | Không mâu thuẫn, giữ nguyên |
| D10 | Rematch | ⏳ ADR-004 (M5) |
| D11 | Disconnect / bỏ trận | ⏳ ADR-003 (M4/M5) |
| D12 | Leaderboard, achievements, progression có trong project brief nhưng không có trong MVP của SAD | ⏳ Post-MVP, cần ADR về an toàn trẻ em trước khi làm |

---

## 5. Plugin & MCP Availability — chính sách ADR-015

| Công cụ | Trạng thái thực tế (2026-12-06) | Dùng cho |
|---|---|---|
| **Superpowers** | ✅ bật | **Ưu tiên**: brainstorming, writing-plans, TDD, systematic-debugging, code review, verification |
| **Ponytail** | ✅ bật | Thay đổi tối giản, `ponytail-review`, `ponytail-audit` |
| **Graphify** | ✅ connector đã kết nối | Phân tích dependency và quan hệ module, **khi đã có code** |
| **Figma** | ✅ connector đã kết nối, có plugin skills | UI/UX, design system, handoff |
| **Vercel** | ✅ connector đã kết nối, có plugin skills | Preview/deploy frontend, **chỉ khi được phê duyệt** |
| Unity, Unreal, roblox-dev | bật nhưng **không dùng** | — |
| headroom-skill | bật | Không liên quan |
| Local MCP: Roblox Studio, Blender | đang chạy trên máy | Không dùng. Blender chỉ xem xét nếu M7.1 chọn pipeline 3D→2D, kèm ADR |

Skill nội bộ `obsidian-vault-sync` chỉ tự nạp khi mở Claude Code tại thư mục chứa `.claude/`. Trong phiên này, mình thực hiện các bước của skill đó thủ công.

---

## 6. Obsidian Vault Integration

| Hạng mục | Kết quả |
|---|---|
| Vault chính | ✅ `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV` (owner xác nhận) |
| `project.local.md` | ⚠️ Chưa điền (Claude không được phép ghi `.claude/`), owner sửa tay |
| MOC | ✅ `obsidian-template/00 - MOC - Vocab Arena.md`, cập nhật **tại chỗ**, không di chuyển hay đổi tên |
| Link | ✅ Mọi wikilink trỏ tới file có thật: SAD, 2 GDD, báo cáo, ADR_INDEX, 7 ADR, CLAUDE, workflow, vault structure. Các mục Architecture, Data Model, Realtime và QA trỏ tới **heading** trong SAD, không tạo note trùng nội dung |
| Note bị xóa, di chuyển hoặc đổi tên | Không có |
| `.obsidian/` | Không chỉnh sửa |
| Excluded files (2026-12-07) | ✅ `frontend/node_modules/`, `backend/build/`, bắt buộc theo ADR-013 (sửa đổi 2026-12-07); owner đặt qua Obsidian UI |
| Nhật ký đồng bộ | Thêm bảng "Sync log" ở cuối MOC |

**Quy tắc đồng bộ từ nay (ADR-013 sửa đổi):** repo và Vault là cùng một thư mục, nên tài liệu chỉ có **một bản**, không cần copy hay mirror. Mỗi lần thêm hoặc đổi tên note, mình cập nhật MOC và ghi vào Sync log.

---

## 7. Missing Components

| Module | Còn thiếu | Milestone |
|---|---|---|
| Commit đầu tiên | `git init`, `.gitignore`, `.gitattributes` đã xong | M0 |
| Backend skeleton (Gradle KTS, JUnit 5) | Đã có file, **chưa build/chạy test** | M1a |
| **Battle domain thuần + test** | Toàn bộ | **M2** |
| Vocabulary/question và nguồn dữ liệu | Toàn bộ, kèm ADR-005 | M3 |
| Frontend skeleton, CI | Toàn bộ | M1b |
| Identity, room, realtime gateway | Toàn bộ, kèm ADR-002 và ADR-011 | M4 |
| Persistence trận đấu, HUD, kết quả | Toàn bộ | M5 |
| Character catalog, select | Toàn bộ (dữ liệu đã có trong GDD) | M6 |
| Phaser renderer, asset nhân vật | Toàn bộ, chưa có asset nào | M7 |
| Accessibility, safety, hosting | Toàn bộ, kèm ADR-006 và ADR-008 | M8–M9 |

---

## 8. Technical Risks

| # | Rủi ro | Mức | Giảm thiểu |
|---|---|---|---|
| T1 | Race giữa answer và timeout; gửi trùng; reconnect cộng điểm hai lần | Cao | M2: domain thuần, mỗi trận xử lý tuần tự, `requestId` idempotent, test race. M5: unique constraint trong DB |
| T2 | Chưa có asset nhân vật nào | Cao | Dùng placeholder; chỉ làm 2 nhân vật trước (Akira, Yuna); chốt pipeline từ sớm (M7.1 chạy song song) |
| T3 | Chưa có nguồn từ vựng | Cao | ADR-005 ở M3; M2 dùng mock data nên không bị chặn |
| T4 | Lệch đồng hồ client/server | TB | Server gửi `deadline` và `serverTimestamp`; client chỉ hiển thị |
| T5 | Phaser lỗi khi Next.js render phía server | TB | Chỉ import Phaser phía client |
| T6 | Câu hỏi vẽ trong canvas khó đọc, kém accessibility | TB | Quiz UI dựng bằng DOM/React; Phaser chỉ vẽ arena |
| T7 | Timer in-memory mất khi server restart | TB | Chấp nhận cho MVP 1 instance (ADR-001); lưu answer events |
| T8 | Pháp lý và an toàn trẻ em | TB | Launch gate, ADR-008 |
| T9 | Path có dấu cách (repo = Vault) | TB | Luôn đặt path trong ngoặc kép; ghi lại nếu công cụ nào lỗi |
| T10 | Claude không tự chạy được test (Maven Central bị chặn) | **Cao** | §2.4: phương án A (mở domain) hoặc B (owner chạy test) |
| T11 | Phạm vi phình to so với đội nhỏ | Cao | Vertical slice, có checkpoint review sau mỗi milestone |
| T12 | Vercel không host được Spring Boot | Chắc chắn | ADR-006: chọn host backend riêng, có chi phí, cần duyệt |

---

## 9. Recommended Architecture

### 9.1. Backend (Gradle Kotlin DSL)

```text
backend/
  build.gradle.kts  settings.gradle.kts  gradlew(.bat)  gradle/wrapper/
  src/main/java/com/vocabarena/
    battle/domain/      ← M2: Java THUẦN, không import Spring/JPA/WebSocket
      BattleConfig, Match, PlayerProgress, Question, AnswerOutcome,
      BattleEvent (BasicAttack, Ultimate, StunStarted, QuestionOpened, PlayerCompleted, MatchResolved),
      WinnerResolver
    battle/application/ ← M5: điều phối, scheduler, persistence
    vocabulary/ question/ room/ character/ identity/ learning/ realtime/ shared/
  src/test/java/com/vocabarena/battle/domain/   ← M2: JUnit 5 + AssertJ
```

Nguyên tắc:

1. Domain nhận `java.time.Clock` để test xác định, không phụ thuộc giờ thật. Domain trả về danh sách `BattleEvent`, không tự gửi WebSocket.
2. Mỗi trận xử lý tuần tự, và mọi chuyển trạng thái (answer, timeout) đi qua cùng một hàm. Nhờ vậy race giữa answer và timeout chỉ có một kết quả.
3. Câu hỏi đi vào domain qua interface `QuestionSet`. M2 dùng mock, M3 thay bằng dữ liệu thật mà không sửa domain.
4. Dùng raw Spring WebSocket với envelope theo ADR-011; không dùng STOMP nếu không có lý do.
5. Migration DB: đề xuất Flyway, chốt ở M1/M3.

### 9.2. Frontend

- React (DOM) phụ trách câu hỏi, 4 đáp án, timer, stun, tiến độ và accessibility.
- Phaser chỉ phụ trách arena và chỉ nhận presentation event, không tính điểm.
- `lib/realtime`: bỏ event trùng `eventId`; khi thiếu `sequence` thì xin snapshot.

### 9.3. Luồng xử lý một câu trả lời

```mermaid
sequenceDiagram
  participant C as Client A
  participant G as Realtime Gateway
  participant B as Battle domain (per-match serial)
  participant D as PostgreSQL
  participant O as Client B
  C->>G: BATTLE_ANSWER_SUBMIT {requestId, questionNumber, optionId}
  G->>B: submit(...)
  B->>B: validate · score · streak/Ultimate · stun · Q15→completionTime (ADR-012)
  B-->>G: BattleEvent[]
  G->>D: persist answer (unique)
  G-->>C: ANSWER_RESULT (private) + attack/stun + QUESTION_STARTED
  G-->>O: PLAYER_PROGRESS_UPDATED + attack/stun (public)
```

---

## 10. Prioritized Implementation Roadmap (đã điều chỉnh)

Mỗi milestone kết thúc bằng **checkpoint review của owner**. Ký hiệu `→` nghĩa là "cần task này xong trước".

### M0 — Nền tảng repo & quyết định *(không có code ứng dụng)*

| ID | Task | Phụ thuộc | Trạng thái |
|---|---|---|---|
| M0.1 | Xác nhận vault và mô hình repo/vault | — | ✅ |
| M0.2 | ADR-001, 012, 013, 014, 015; SAD v1.1; MOC | M0.1 | ✅ |
| M0.3 | Kiểm tra môi trường bằng PowerShell | — | ✅ (§2.3) |
| M0.4 | ~~Tạo `C:\Projects\VocabArena`~~ → repo = thư mục Vault (ADR-013 sửa đổi) | — | ✅ |
| M0.5 | Kiểm tra file → `.gitignore` + `.gitattributes` → `git init -b main` | M0.4 | ✅ |
| M0.6 | Commit đầu tiên (owner, trên Windows) | M0.5 | ⏳ |
| M0.7 | Duyệt ADR-010 | — | ✅ |
| M0.8 | Chọn môi trường chạy test (§2.4: A hoặc B) | — | ⏳ **chặn M2** |

**Skills:** `superpowers:brainstorming` (nếu ADR có nhiều phương án), `superpowers:verification-before-completion`.

### M1a — Backend skeleton tối thiểu *(đủ để chạy test cho M2)*

| ID | Task | Phụ thuộc |
|---|---|---|
| M1a.1 | Project Gradle Kotlin DSL + Gradle Wrapper 8.14.3, Java toolchain 21, Spring Boot 4.1.0 (import BOM kiểu Gradle-native) — ✅ đã tạo file | M0.3, M0.5 |
| M1a.2 | JUnit 5 + AssertJ (qua `spring-boot-starter-test`); test `contextLoads` — ⏳ **chưa chạy** | M1a.1, M0.8 |
| M1a.3 | Package `com.vocabarena.battle.domain` rỗng; quy ước code | M1a.1 |

**Skills:** `ponytail` (không thêm dependency thừa), `superpowers:verification-before-completion`.

### M2 — Core Battle Logic & Tests ⭐ *(TDD, domain thuần, mock data)*

Quy trình mỗi task: **viết test đỏ → viết logic tối thiểu cho test xanh → refactor**.

| ID | Task (test viết trước) | Phụ thuộc |
|---|---|---|
| M2.1 | `BattleConfig` bất biến (15 câu, 4 phương án, 12 000 ms, stun 3 000 ms, ngưỡng Ultimate 3) + `MockQuestionSet` (15 câu × 4 phương án, đúng 1 đáp án đúng, `optionId` ổn định) | M1a |
| M2.2 | Tạo trận 2 người, cùng 15 câu, cùng thứ tự; validate mock | M2.1 |
| M2.3 | Trả lời đúng: +1, streak +1, `BasicAttack`, mở câu tiếp theo ngay | M2.2 |
| M2.4 | Ultimate: câu đúng thứ 3 liên tiếp phát `Ultimate` **thay** Basic, streak về 0; chuỗi 6 câu đúng liên tiếp → 2 Ultimate | M2.3 |
| M2.5 | Trả lời sai: 0 điểm, reset streak, `StunStarted` 3 000 ms, khóa input, mở câu tiếp theo khi hết stun | M2.3 |
| M2.6 | Timeout (**theo ADR-010**): hết 12 s → xử lý như câu sai; deadline tính từ lúc mở câu | M2.5, M0.7 |
| M2.7 | Từ chối lệnh: trả lời khi đang stun, sai câu hiện tại, câu đã ghi nhận, người không thuộc trận, trận chưa bắt đầu | M2.5 |
| M2.8 | Idempotency theo `requestId`; race answer-vs-timeout cho ra đúng một kết quả | M2.6 |
| M2.9 | Hoàn thành 15 câu → `WAITING_FOR_OPPONENT`, không nhận thêm đáp án; **completion time theo ADR-012** (câu 15 đúng / sai / timeout; stun câu 1–14 có tính) | M2.6 |
| M2.10 | `WinnerResolver`: số câu đúng → completion time thấp hơn → hòa; kết quả chỉ chốt khi cả hai hoàn thành | M2.9 |
| M2.11 | Bảng đối chiếu 15 Acceptance Criteria (GDD Battle §11) và bảng ví dụ streak (GDD Character §5.2) với test | M2.1–M2.10 |
| M2.12 | Review: `superpowers:requesting-code-review` + `ponytail:ponytail-review`; chạy Graphify sau khi đẩy repo lên GitHub nếu bạn muốn | M2.11 |

**Kết quả cuối M2:** `./gradlew test` xanh và báo cáo độ phủ theo từng luật. Domain không import Spring, DB hay WebSocket.

> **Trạng thái 2026-12-06:** M2.1–M2.11 đã code xong theo TDD; 40 test xanh trong sandbox cloud (dùng bản thay thế JUnit tạm). Xem [[M2_BATTLE_DOMAIN_TESTS]]. ✅ Đã xác nhận bằng `gradlew test`; M2.12 review xong.
**Skills:** `superpowers:test-driven-development` (bắt buộc), `superpowers:systematic-debugging`, `superpowers:writing-plans` (lập kế hoạch chi tiết M2 trước khi code), `superpowers:verification-before-completion`.

### M1b — Frontend skeleton & CI *(song song hoặc ngay sau M2)*

| ID | Task | Phụ thuộc |
|---|---|---|
| M1b.1 | Next.js + TypeScript strict + ESLint/Prettier + 1 test | M0.3 (Node), M0.6 |
| M1b.2 | CI (GitHub Actions): `gradlew test` + build frontend | M1a, M1b.1 |
| M1b.3 | `.env.example` (chỉ placeholder) | M1b.1 |

> **Trạng thái 2026-12-06:** ✅ M1b.1 khung Next.js 16.5 + TS strict + ESLint + Prettier + Vitest (2 test) — lint/test/build xanh trong cloud. ✅ M1b.3 `.env.example`. 🟡 M1b.2 CI: file nằm ở `infra/ci/ci.yml`, owner chép sang `.github/workflows/` (Claude không được ghi vào `.github`). [[ADR-017-frontend-dependencies|ADR-017]].

**Skills:** `vercel:react-best-practices`, `ponytail`.

### M3 — Vocabulary System → tích hợp vào Battle Engine

| ID | Task | Phụ thuộc |
|---|---|---|
| M3.1 | ADR-005 (nguồn từ vựng, CEFR) + ADR-009 (chiều dịch) | — |
| M3.2 | PostgreSQL cục bộ (Docker hoặc cài trực tiếp) + Flyway | M0.3 |
| M3.3 | Migration vocabulary, topics, quiz_questions, quiz_options | M3.2, M3.1 |
| M3.4 | Seed MVP do người biên tập (một vài topic, A1–B1, cả 2 chiều dịch) | M3.3 |
| M3.5 | Question generator (distractor cùng topic/level) → triển khai `QuestionSet` thật | M3.4, M2 |
| M3.6 | Battle engine chạy với dữ liệu thật; **toàn bộ test M2 vẫn xanh** | M3.5 |
| M3.7 | Solo practice API + UI + danh sách ôn tập | M3.5, M1b |

> **Trạng thái 2026-12-06:** ✅ M3.5 bộ tạo câu hỏi. ✅ ADR-005/009/016 đã duyệt. 🟡 M3.2–M3.4 đã viết code: PostgreSQL bằng Docker/Testcontainers, Flyway V1, nạp CSV khi khởi động, dữ liệu mẫu nháp (DRAFT) cho animals/food, [[backend/src/main/resources/content/vocabulary/CONTENT_GUIDE|CONTENT_GUIDE]]. ✅ `gradlew test` trên máy owner: 67/67 xanh (22:30). ⏳ Chờ owner duyệt nghĩa tiếng Việt. ✅ M3.7 luyện tập một mình: API REST ([[PRACTICE_API]]) + trang `/practice` (chọn chủ đề/cấp độ/chiều dịch → 10 câu do server chấm → danh sách từ cần ôn). Frontend 8/8 test xanh trong cloud; backend +11 test (7 thuần xanh trong cloud, 4 HTTP chờ chạy `gradlew test`).

**Skills:** TDD; Figma (`figma-generate-design`) và `frontend-design` cho màn practice.

### M4 — Identity, Room & Realtime Gateway

> **Trạng thái 2026-12-06:** ✅ ADR-002, ADR-011 đã duyệt. 🟡 M4.1 tài khoản (backend) đã viết code: đăng ký/đăng nhập/đăng xuất, Google (tùy chọn), cookie phiên, CSRF, khóa tạm khi sai mật khẩu — [[AUTH_API]]. ✅ `gradlew test` 95/95 xanh (23:54). ✅ M4.2 giao diện `/login`, `/register`, `/profile` + thanh tài khoản (20/20 test frontend xanh trong cloud). Tiếp theo: M4.3 phòng chơi → M4.4 WebSocket.

> **Trạng thái 2026-12-07:** ✅ ADR-004 đã duyệt. 🟡 M4.3 phòng riêng: domain `room` (mã 6 ký tự, tối đa 2 người, chủ phòng đổi cấu hình/mời khách ra, sẵn sàng, tự đóng 15/30 phút) + REST [[ROOM_API]] + trang `/rooms` (lobby hỏi lại mỗi 2 giây). Test thuần 85/85 và frontend 23/23 xanh trong cloud; chờ `gradlew test` (RoomApiIntegrationTest). Tiếp theo: M4.4 WebSocket.

> **Trạng thái 2026-12-07 (2):** ✅ M4.3 xanh (`gradlew test` 107/107). Đã duyệt dependency `spring-boot-starter-websocket`. 🟡 M4.4: cổng WebSocket `/ws` (envelope ADR-011, kiểm tra Origin + cookie phiên), lobby nhận `ROOM_UPDATED`/`ROOM_LEFT` thay cho hỏi lại mỗi 2 giây — [[ROOM_API]]. Frontend 24/24 xanh trong cloud; chờ `gradlew test`. Tiếp theo: M5 trận đấu (vertical slice).

> **Trạng thái 2026-12-07 (3):** ✅ M4.4 xanh (109/109). ✅ ADR-003 duyệt (phương án A). 🟡 M5.1 backend trận đấu: phòng có thêm trạng thái `IN_MATCH`/`AFTER_MATCH` + đấu lại; `BattleService` tạo trận khi cả hai sẵn sàng (đếm ngược 3 giây), đồng hồ máy chủ chạy 200 ms/lần, lưu kết quả vào `V3__matches.sql` (matches, match_players, match_questions, match_answers). Test thuần 88/88 xanh trong cloud; chờ `gradlew test` (BattleIntegrationTest chơi đủ 15 câu). Tiếp theo: M5.2 lệnh trả lời và sự kiện trận qua WebSocket.

> **Trạng thái 2026-12-07 (4):** ✅ M5.1 xanh (113/113). 🟡 M5.2: trả lời qua WebSocket (`BATTLE_ANSWER_SUBMIT` + `requestId`), sự kiện trận theo tên GDD §8.3 gửi riêng cho từng người (YOU/OPPONENT, không lộ đáp án câu sau, không lộ account id), `BATTLE_STATE` khi kết nối lại, `BATTLE_RESULT` kèm danh sách ôn tập — [[BATTLE_API]]. Chờ `gradlew test` (trận đủ 15 câu qua WebSocket). Tiếp theo: M5.3 giao diện trận đấu và màn kết quả.

> **Trạng thái 2026-12-07 (5):** ✅ M5.2 xanh (114/114). ✅ M5.3 giao diện trận đấu (đồ họa tạm bằng chữ): đếm ngược 3 giây, câu hỏi + 4 đáp án, đồng hồ 12 giây theo giờ máy chủ, choáng 3 giây, combo x/3, dòng hiệu ứng đòn cơ bản và chiêu cuối, tiến độ đối thủ, màn kết quả (thắng/thua/hòa, bảng số liệu, danh sách từ cần ôn) và nút "Đấu lại". Frontend 30/30 xanh, lint, tsc và build sạch. **➡️ MVP đầu tiên chơi được.** Tiếp theo: M6 chọn nhân vật.

> **Trạng thái 2026-12-07 (6):** ✅ M5.3 commit. ✅ Chốt thời gian chọn nhân vật: 30 giây rồi tự khóa (nhân vật đang chọn, hoặc ngẫu nhiên). 🟡 M6: seed 4 nhân vật + 8 kỹ năng theo GDD Character v1.0 (`V4__characters.sql`), `GET /api/v1/characters`, màn chọn nhân vật + LOCK IN (cho phép chọn trùng), đòn đánh gửi `characterId/skillId/animationKey/vfxKey/sfxKey` lấy từ whitelist, nhân vật đã khóa lưu cùng trận. Test: backend 117/117 (chạy trong cloud bằng jar Spring 4.1 trong Gradle cache của bạn + PostgreSQL 16), frontend 31/31, lint/tsc/build sạch. Tiếp theo: M7 Phaser.

ADR-002 (auth) và ADR-011 (contract) → auth tối thiểu → room (mã khó đoán, có hạn, tối đa 2 người, ready, host config) → WebSocket gateway (auth, envelope, sequence, rate limit) → snapshot và reconnect → test với 2 client.
**Skills:** TDD, systematic-debugging, Graphify (phân tích dependency giữa module).

### M5 — Battle Vertical Slice *(đồ họa placeholder)*

Migration `match_*` có unique constraint → nối domain M2 với gateway và scheduler → HUD React → màn kết quả và danh sách ôn tập → E2E (tạo phòng → 15 câu → kết quả). ADR-003 và ADR-004 chốt trước bước này.
**➡️ Đây là bản MVP đầu tiên chơi được.**

### M6 — Character Catalog & Select

Seed 4 nhân vật và 8 skill theo GDD Character v1.0 → `GET /api/v1/characters` → Select, LOCK IN, mirror match → server phát key nằm trong whitelist.
**Skills:** Figma, `frontend-design`.

### M7 — Phaser Presentation

M7.1 chốt pipeline art (có thể bắt đầu song song từ M2) → Scene + AnimationController (9 state, độ ưu tiên, hàng đợi) → manifest và fallback → Reduced Motion → Akira và Yuna → Ren và Sora (chỉ khi pipeline đã ổn định).

### M8 — Results, Review, Accessibility, Safety

Giao diện mobile, điều hướng bằng bàn phím, độ tương phản, tắt/chỉnh âm lượng, không có flash mạnh, kiểm duyệt nickname, rà soát quyền riêng tư. **Skills:** `frontend-design`, `ponytail:ponytail-audit`.

### M9 — Hardening & Closed Beta

Load test, restart giữa trận, ADR-006 (hosting, có chi phí), deploy frontend qua Vercel **khi được duyệt**, ADR-008 làm điều kiện trước beta. **Skills:** `vercel:deployments-cicd`, `superpowers:finishing-a-development-branch`.

### Sơ đồ phụ thuộc

```mermaid
flowchart LR
  M0 --> M1a --> M2 --> M3 --> M5
  M0 --> M1b --> M3
  M1b --> M4 --> M5 --> M6 --> M7 --> M8 --> M9
  ADR010[ADR-010] --> M2
  ADR011[ADR-011] --> M4
  M71[M7.1 art pipeline] -.song song.-> M7
```

---

## 11. Checklist phê duyệt trước khi coding

| # | Hạng mục | Trạng thái |
|---|---|---|
| 1 | Vault Obsidian | ✅ Đã xác nhận |
| 2 | Stack + Gradle Kotlin DSL | ✅ ADR-001 |
| 3 | Git, repo = thư mục Vault | ✅ ADR-013 (sửa đổi), đã `git init`; ⏳ commit đầu tiên |
| 4 | Completion time (phương án A) | ✅ ADR-012 |
| 5 | M2 trước M3 | ✅ ADR-014 |
| 6 | Chính sách plugin | ✅ ADR-015 |
| 7 | Môi trường Windows | ✅ (npm: xử lý Execution Policy trước M1b) |
| 8 | ADR-010 | ✅ Accepted |
| 9 | Phê duyệt báo cáo | ✅ 2026-12-06 |
| 10 | Môi trường chạy test cho TDD (§2.4) | ⏳ **chặn M2** |

ADR-011 chỉ cần chốt trước M4, nên không chặn M2.

---

## 12. Nhật ký Discovery

**v1.0 (2026-12-06):** đọc toàn bộ `CLAUDE.md`, `README.md`, `docs/*`, `.claude/*`, `obsidian-template/*`, `.obsidian/*.json`; quét từ khóa v1.1/crossover; chạy `git status` (chưa phải repo); kiểm tra plugin, connector và local MCP.

**v2.0 (2026-12-06):** chỉnh SAD v1.0 → v1.1 bằng thay thế chuỗi có kiểm tra (mỗi chuỗi khớp đúng 1 lần, đã xem lại bằng diff); tạo 8 file trong `docs/adr/`; cập nhật MOC tại chỗ; viết lại báo cáo này. Ghi `.claude/project.local.md` **bị từ chối**. **Không** chỉnh 2 GDD, `.obsidian/` hay bất kỳ note nào khác. **Không** cài đặt gì. **Không** viết code.

**v2.1 (2026-12-06):** ADR-010 → Accepted; ADR-013 sửa đổi; SAD v1.2; ghi kết quả PowerShell; thử kết nối Maven Central từ cả hai shell (bị chặn); xem trước Git bằng bản sao tạm rồi chạy `git init -b main` và `core.fileMode=false` (**chưa commit**); tạo `.gitignore`, `.gitattributes`, `backend/` (Gradle KTS, wrapper 8.14.3, Spring Boot 4.1.0, class ứng dụng, test `contextLoads`). **Chưa chạy được build/test nào.**
