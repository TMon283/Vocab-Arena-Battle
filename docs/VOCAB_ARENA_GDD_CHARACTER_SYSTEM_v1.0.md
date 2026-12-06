# VOCAB ARENA — GAME DESIGN DOCUMENT
## Character System v1.0

**Trạng thái:** Đề xuất thiết kế để tích hợp vào GDD tổng thể  
**Phiên bản:** 1.0  
**Phạm vi:** Character Catalog, Character Select, Skills, Animation, VFX, Progression và tích hợp Battle System  
**Đối tượng người chơi:** 10–18 tuổi  
**Tài liệu liên quan:** `VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md`

> Nguyên tắc nền tảng: Nhân vật tạo bản sắc hình ảnh và cảm xúc cho trận đấu. Nhân vật không tạo lợi thế về kiến thức, tốc độ trả lời, số câu đúng hoặc kết quả thắng thua.

---

# 1. Character System Overview

## 1.1. Mục tiêu

Character System chịu trách nhiệm quản lý toàn bộ vòng đời nhân vật trong Vocab Arena:

- Cung cấp danh sách nhân vật có thể lựa chọn.
- Mô tả ngoại hình, tính cách, nguyên tố và phong cách chiến đấu của từng nhân vật.
- Định nghĩa bộ kỹ năng riêng cho mỗi nhân vật.
- Kết nối skill event từ Battle System với animation, VFX và SFX tương ứng.
- Quản lý trạng thái animation trong đấu trường.
- Quản lý nhân vật người chơi được phép sử dụng và các tùy chọn cosmetic ở những phiên bản sau.

## 1.2. Design Pillars

### Pillar A — Distinct Identity

Mỗi nhân vật phải có silhouette, bảng màu, phong cách chuyển động, âm thanh và ngôn ngữ hiệu ứng riêng. Người chơi có thể nhận diện nhân vật chỉ qua hình dáng hoặc hiệu ứng tấn công.

### Pillar B — Equal Competitive Power

Tất cả nhân vật có cùng giá trị gameplay:

- Cùng kích hoạt Basic Attack khi trả lời đúng.
- Cùng điều kiện kích hoạt Ultimate sau 3 câu đúng liên tiếp.
- Không có bonus điểm, bonus tốc độ, giảm stun hoặc tăng xác suất trả lời đúng.
- Không có HP, sát thương hoặc chỉ số nhân vật ảnh hưởng đến điều kiện thắng.
- Nhân vật đắt tiền, hiếm hoặc mở khóa muộn không được mạnh hơn.

### Pillar C — Readable Combat

Người chơi phải nhìn thấy và hiểu được sự kiện chiến đấu đang xảy ra, nhưng animation/VFX không được che câu hỏi, đáp án, đồng hồ hoặc thông tin tiến độ.

### Pillar D — Safe for Young Players

Thiết kế phù hợp nhóm tuổi 10–18:

- Phong cách anime/fantasy, không máu me hoặc bạo lực trực diện.
- Trang phục phù hợp lứa tuổi, không sexualize nhân vật.
- Không tạo nhân vật hoặc cosmetic có nội dung xúc phạm, phân biệt hay gây hại.
- Không dùng gacha trả phí để mở nhân vật có sức mạnh vượt trội.

---

# 2. Scope theo giai đoạn

| Giai đoạn | Phạm vi Character System |
|---|---|
| Prototype kỹ thuật | 2 nhân vật, mỗi nhân vật có Idle, Basic Attack, Ultimate, Stun, Hit Reaction, Victory và Defeat |
| Public MVP | 4 nhân vật nguyên bản, Character Select, 2 skill/nhân vật, VFX/SFX riêng |
| Post-MVP | Skin/cosmetic, thêm nhân vật, animation variant, character story và sự kiện theo mùa |

**Quyết định phạm vi:** Chỉ làm 2 nhân vật để kiểm chứng pipeline trong prototype. Bản MVP công khai hướng tới roster 4 nhân vật. Không mở rộng roster trước khi pipeline animation/VFX của hai nhân vật đầu tiên hoạt động ổn định.

---

# 3. Character Data Structure

Mỗi nhân vật được chia thành các nhóm dữ liệu độc lập để dễ mở rộng.

## 3.1. Identity Data

| Field | Type | Mô tả |
|---|---|---|
| `characterId` | String | ID ổn định, ví dụ `akira` |
| `displayName` | String | Tên hiển thị |
| `title` | String | Danh hiệu, ví dụ `Flame Striker` |
| `element` | Enum | `FIRE`, `ICE`, `WIND`, `LIGHT` |
| `archetype` | Enum | Nhãn phong cách chiến đấu, chỉ mang tính hình ảnh |
| `shortBio` | String | Giới thiệu ngắn |
| `lore` | String | Câu chuyện nhân vật, tùy chọn |
| `releaseVersion` | String | Phiên bản nhân vật được phát hành |
| `isPlayable` | Boolean | Nhân vật có thể được chọn hay không |

`element` và `archetype` chỉ dùng để phân loại hình ảnh/nội dung. Không tạo hệ khắc chế nguyên tố hoặc bonus sát thương trong v1.0.

## 3.2. Visual Data

| Field | Type | Mô tả |
|---|---|---|
| `portraitAssetKey` | String | Ảnh chân dung dùng trong Character Select |
| `selectArtworkKey` | String | Artwork nhân vật trên màn hình chọn |
| `battleAtlasKey` | String | Sprite atlas hoặc skeletal asset trong trận |
| `animationManifestKey` | String | Manifest ánh xạ animation state |
| `vfxManifestKey` | String | Manifest VFX |
| `sfxManifestKey` | String | Manifest âm thanh |
| `victoryBackgroundKey` | String | Background/overlay kết thúc trận, nếu có |

Client chịu trách nhiệm tải và render asset. Server chỉ gửi `characterId`, `skillId`, `animationKey`, `vfxKey` đã được whitelist; không gửi đường dẫn file tùy ý để client thực thi.

## 3.3. Skill Data

Mỗi nhân vật có đúng hai skill trong v1.0:

1. `BASIC` — kích hoạt khi người chơi trả lời đúng, trừ khi câu đúng đó kích hoạt Ultimate.
2. `ULTIMATE` — kích hoạt ở câu đúng thứ ba của một chuỗi 3 câu đúng liên tiếp; thay thế Basic Attack của câu đó.

| Field | Type | Mô tả |
|---|---|---|
| `skillId` | String | ID kỹ năng duy nhất |
| `characterId` | String | Nhân vật sở hữu skill |
| `skillType` | Enum | `BASIC` hoặc `ULTIMATE` |
| `displayName` | String | Tên kỹ năng |
| `trigger` | Enum | `CORRECT_ANSWER` hoặc `THREE_CORRECT_STREAK` |
| `animationKey` | String | Animation cần phát |
| `vfxKey` | String | Hiệu ứng cần phát |
| `sfxKey` | String | Âm thanh cần phát |
| `durationMs` | Integer | Thời lượng trình diễn mục tiêu |
| `cameraProfile` | String | Cấu hình camera, nếu có |

Không lưu `damage`, `criticalRate`, `attackSpeed`, `cooldownReduction` hoặc chỉ số tương tự như thông số gameplay trong v1.0. Đòn tấn công chỉ là biểu diễn trực quan của câu trả lời đúng.

---

# 4. Character Roster v1.0

Tên nhân vật và skill bên dưới là concept nguyên bản đang đề xuất. Có thể thay đổi tên sau khi kiểm tra trùng thương hiệu/IP.

## 4.1. Akira — Flame Striker

**Element:** FIRE  
**Combat Identity:** Kiếm sĩ lửa, quyết đoán, dứt khoát, chuyển động mạnh.  
**Visual Direction:** Tông đỏ, cam, đen; silhouette kiếm sĩ; hiệu ứng lửa có đường nét sắc và hướng chuyển động rõ.

### Basic Skill — Blazing Slash

- **Trigger:** Người chơi trả lời đúng, nhưng không kích hoạt Ultimate.
- **Animation:** Akira hạ trọng tâm, rút kiếm, lao nhẹ về phía trước và chém ngang.
- **VFX:** Vệt kiếm lửa cong, ember particles và impact burst nhỏ.
- **SFX:** Tiếng rút kiếm, tiếng chém gọn và âm thanh lửa.
- **Duration target:** 650–900 ms.

### Ultimate Skill — Phoenix Burst

- **Trigger:** Câu trả lời đúng thứ ba liên tiếp trong chuỗi.
- **Animation:** Akira nâng kiếm, lửa hội tụ thành hình phượng hoàng rồi thực hiện đòn chém kết thúc.
- **VFX:** Phoenix silhouette, flame trail và burst ở điểm va chạm.
- **SFX:** Âm thanh tích tụ năng lượng ngắn, tiếng phượng hoàng và impact.
- **Duration target:** 1,400–1,900 ms.
- **Presentation:** Có thể zoom camera nhẹ nhưng phải giữ câu hỏi kế tiếp dễ đọc.

### Signature Victory

Akira tra kiếm, một vòng lửa nhỏ xoay quanh lưỡi kiếm rồi tan thành các đốm sáng.

## 4.2. Yuna — Frost Mage

**Element:** ICE  
**Combat Identity:** Pháp sư băng, chính xác, thanh thoát, chuyển động mềm.  
**Visual Direction:** Xanh băng, trắng, bạc; tinh thể, tuyết và các đường hình học trong suốt.

### Basic Skill — Frost Needle

- **Trigger:** Người chơi trả lời đúng, nhưng không kích hoạt Ultimate.
- **Animation:** Yuna đưa tay hoặc trượng về phía trước, tạo một mũi băng và phóng về phía đối thủ.
- **VFX:** Ice shard, frost trail và crystal impact.
- **SFX:** Âm thanh tinh thể kết tinh, tiếng phóng và tiếng va chạm trong trẻo.
- **Duration target:** 650–900 ms.

### Ultimate Skill — Crystal Blizzard

- **Trigger:** Câu trả lời đúng thứ ba liên tiếp trong chuỗi.
- **Animation:** Yuna xoay trượng, tạo vòng ma pháp; các tinh thể băng xuất hiện và lao về phía đối thủ.
- **VFX:** Vòng sigil băng, snow particles, crystal burst.
- **SFX:** Âm thanh ma pháp băng và tiếng tinh thể vỡ nhẹ.
- **Duration target:** 1,400–1,900 ms.

### Signature Victory

Yuna chạm nhẹ vào một tinh thể băng lơ lửng; tinh thể tỏa sáng rồi vỡ thành bụi tuyết.

## 4.3. Ren — Wind Phantom

**Element:** WIND  
**Combat Identity:** Chiến binh tốc độ, linh hoạt, chuyển động nhanh và gọn.  
**Visual Direction:** Xanh lá, ngọc lục bảo, trắng; dải gió, lá và đường chuyển động mảnh.

### Basic Skill — Gale Dash

- **Trigger:** Người chơi trả lời đúng, nhưng không kích hoạt Ultimate.
- **Animation:** Ren lướt nhanh qua một đoạn ngắn và tạo đường chém gió.
- **VFX:** Wind arc, speed lines và leaf particles.
- **SFX:** Tiếng gió lướt, tiếng chém nhẹ.
- **Duration target:** 600–850 ms.

### Ultimate Skill — Tempest Spiral

- **Trigger:** Câu trả lời đúng thứ ba liên tiếp trong chuỗi.
- **Animation:** Ren xoay người, tạo lốc xoáy và phóng luồng gió về phía đối thủ.
- **VFX:** Spiral vortex, nhiều wind trails và impact ring.
- **SFX:** Âm thanh gió tăng dần và kết thúc bằng một tiếng impact rõ.
- **Duration target:** 1,400–1,900 ms.

### Signature Victory

Ren xoay người, một dải gió cuốn chiếc lá qua vai rồi biến mất.

## 4.4. Sora — Light Guardian

**Element:** LIGHT  
**Combat Identity:** Hộ vệ ánh sáng, bình tĩnh, chính xác, có cảm giác cao quý.  
**Visual Direction:** Vàng nhạt, trắng, xanh trời; tia sáng, vòng tròn và các hạt sáng nhỏ.

### Basic Skill — Lumen Shot

- **Trigger:** Người chơi trả lời đúng, nhưng không kích hoạt Ultimate.
- **Animation:** Sora đưa tay hoặc vũ khí về phía trước, phóng một luồng sáng có hình dáng rõ.
- **VFX:** Light projectile, subtle glow và impact sparkle.
- **SFX:** Âm thanh ánh sáng trong, ngắn và không quá chói.
- **Duration target:** 650–900 ms.

### Ultimate Skill — Stellar Nova

- **Trigger:** Câu trả lời đúng thứ ba liên tiếp trong chuỗi.
- **Animation:** Sora tạo một vòng sigil, triệu hồi các điểm sáng rồi giải phóng một đợt năng lượng hình ngôi sao.
- **VFX:** Star sigil, radial light rays và controlled bloom.
- **SFX:** Âm thanh tích tụ rồi phát sáng bùng nổ.
- **Duration target:** 1,400–1,900 ms.

### Signature Victory

Sora nâng tay, một vòng sao nhỏ xuất hiện phía sau rồi từ từ tan thành ánh sáng.

---

# 5. Skill Trigger và Combo Integration

Character System phải tuân thủ tuyệt đối Battle System v1.0.

## 5.1. Basic Attack

Khi server xác nhận đáp án đúng:

1. Tăng `correctCount` thêm 1.
2. Tăng `correctStreak` thêm 1.
3. Nếu `correctStreak` chưa đạt mốc 3: phát `BASIC_ATTACK_EVENT`.
4. Client chọn skill Basic của `characterId` đang khóa trong trận và phát animation/VFX/SFX.

## 5.2. Ultimate

Khi server xác nhận câu đúng thứ ba liên tiếp:

1. Tăng `correctCount` thêm 1.
2. Phát `ULTIMATE_ATTACK_EVENT`, không phát Basic Attack cho cùng câu đó.
3. Đặt `correctStreak = 0` sau khi ghi nhận Ultimate.
4. Chuỗi mới bắt đầu từ câu đúng tiếp theo.

Ví dụ:

| Kết quả câu | `correctStreak` | Skill |
|---|---:|---|
| Đúng câu 1 | 1 | Basic |
| Đúng câu 2 | 2 | Basic |
| Đúng câu 3 | Reset về 0 | Ultimate |
| Đúng câu 4 | 1 | Basic |
| Sai câu 5 | Reset về 0 | Không tấn công, Stun 3 giây |
| Đúng câu 6 | 1 | Basic |

## 5.3. Sai hoặc hết giờ

- Character phát `STUN` animation và VFX riêng.
- `correctStreak` reset về 0 theo Battle System.
- Người chơi bị khóa thao tác trong 3 giây ở cấp Battle System.
- Stun animation không được giữ nhân vật ở trạng thái khóa sau khi server đã gửi `PLAYER_STUN_ENDED`.

## 5.4. Bị đối thủ tấn công

Phải phân biệt hai trạng thái:

- `STUN`: Hình phạt do chính người chơi trả lời sai/hết giờ; có khóa thao tác 3 giây.
- `HIT_REACT`: Phản ứng hình ảnh khi đối thủ tung đòn trúng; không khóa thao tác, không làm thay đổi timer hoặc kết quả.

Đối thủ tấn công không được làm người chơi mất quyền trả lời hoặc chịu thêm hình phạt. Điều này bảo đảm mỗi người chỉ chịu penalty từ câu trả lời của chính mình.

---

# 6. Animation State Machine

## 6.1. Danh sách state

| State | Mục đích | Trigger |
|---|---|---|
| `IDLE` | Đứng chờ | Trạng thái mặc định |
| `INTRO` | Giới thiệu nhân vật đầu trận | `BATTLE_STARTED` |
| `BASIC_ATTACK` | Đánh thường | `BASIC_ATTACK_EVENT` |
| `ULTIMATE` | Đánh Ultimate | `ULTIMATE_ATTACK_EVENT` |
| `STUN` | Choáng do trả lời sai/hết giờ | `PLAYER_STUN_STARTED` |
| `HIT_REACT` | Phản ứng khi bị đối thủ đánh | Combat impact event |
| `VICTORY` | Hoạt ảnh chiến thắng | Kết quả thắng |
| `DEFEAT` | Hoạt ảnh thất bại | Kết quả thua |
| `DRAW` | Hoạt ảnh hòa | Kết quả hòa |

## 6.2. State Priority

Thứ tự ưu tiên trình diễn:

1. `VICTORY`, `DEFEAT`, `DRAW` — trạng thái kết thúc trận.
2. `ULTIMATE` — kỹ năng đặc biệt.
3. `STUN` — hình phạt cá nhân.
4. `BASIC_ATTACK` — đòn cơ bản.
5. `HIT_REACT` — phản ứng va chạm có thể chạy ở animation layer riêng.
6. `IDLE` — mặc định.

`INTRO` chỉ được dùng ở giai đoạn mở trận trước khi câu hỏi đầu tiên được mở.

## 6.3. Không khóa gameplay bởi animation

- Battle state và Animation state là hai state machine riêng.
- Câu hỏi tiếp theo mở theo điều kiện server, không phụ thuộc animation đã kết thúc hay chưa.
- Input chỉ bị khóa bởi quy tắc câu hỏi, thời gian và Stun của Battle System.
- Nếu client đang phát Basic Attack nhưng nhận Ultimate, Ultimate có quyền thay thế animation Basic.
- Nếu client nhận nhiều event gần nhau, đưa event vào hàng đợi trình diễn có giới hạn; không được thay đổi `correctCount` hoặc trạng thái trận dựa trên animation.
- Animation kết thúc phải tự quay lại `IDLE` nếu không có state ưu tiên khác.

## 6.4. Animation Layer đề xuất

- Base Layer: Idle, Intro, Attack, Ultimate, Stun, Victory/Defeat.
- Overlay Layer: Aura, glow, elemental particles.
- Impact Layer: Hit spark, screen shake, impact flash.
- UI Layer: Combo, skill-ready indicator, score feedback.

Nếu dùng sprite sheet đơn giản, các layer có thể được ghép thành scene/container thay vì skeletal layers.

---

# 7. Character Select System

## 7.1. User Flow

1. Hai người vào phòng và xác nhận Ready.
2. Room host khóa chủ đề, độ khó, chiều dịch và cấu hình trận.
3. Cả hai chuyển sang Character Select.
4. Mỗi người xem portrait, tên, element, mô tả và preview skill.
5. Người chơi chọn một nhân vật được phép sử dụng.
6. Mỗi người xác nhận `LOCK IN`.
7. Server xác thực lựa chọn và khóa `characterId` cho trận.
8. Khi cả hai đã lock-in, chuyển sang Battle Preparation.

## 7.2. Quy tắc lựa chọn

- Trong MVP, cả 4 nhân vật khởi đầu được mở khóa để phục vụ thử nghiệm công bằng.
- Cho phép hai người chọn cùng một nhân vật (mirror match) trong v1.0 để giảm độ phức tạp và tránh người chơi bị mất lựa chọn yêu thích.
- Không cho đổi nhân vật sau khi cả hai đã Lock In.
- Nếu một người rời phòng trước khi trận bắt đầu, lựa chọn được giải phóng khi quay lại Character Select.
- Nếu mất kết nối sau khi trận bắt đầu, nhân vật đã chọn vẫn được khóa cho trận đó.

## 7.3. Character Select UI

Thông tin hiển thị:

- Character portrait và full-body artwork.
- Tên và danh hiệu.
- Element và một câu giới thiệu phong cách.
- Preview Basic Attack.
- Preview Ultimate.
- Trạng thái người chơi đã chọn/đã khóa.
- Nút `LOCK IN`.

Không hiển thị stat chiến đấu hoặc rarity trong MVP vì không có chỉ số gameplay khác nhau.

---

# 8. Character Ownership và Progression

## 8.1. MVP

- Tất cả 4 nhân vật có sẵn cho tất cả tài khoản thử nghiệm.
- Không dùng gacha.
- Không bán chỉ số hoặc kỹ năng mạnh hơn.
- Không yêu cầu người chơi phải thắng nhiều trận mới có thể dùng nhân vật cân bằng.

## 8.2. Post-MVP

Có thể mở rộng hệ thống cosmetic:

- Skin trang phục.
- Color variant.
- Victory pose variant.
- Emote hình ảnh có sẵn.
- Character profile frame.

Cosmetic có thể mở khóa qua nhiệm vụ học tập, sự kiện hoặc thành tựu. Nếu triển khai mua hàng, chỉ bán cosmetic; phải thiết kế phù hợp quy định và cơ chế bảo vệ người dùng chưa thành niên.

Không áp dụng loot box/gacha trả phí cho trẻ em trong định hướng sản phẩm.

---

# 9. Animation và VFX Production Pipeline

## 9.1. Asset Checklist cho mỗi nhân vật

| Asset | Prototype | Public MVP |
|---|---:|---:|
| Portrait | Bắt buộc | Bắt buộc |
| Character Select Artwork | Bắt buộc | Bắt buộc |
| Idle | Bắt buộc | Bắt buộc |
| Intro | Có thể dùng chung | Bắt buộc hoặc biến thể |
| Basic Attack | Bắt buộc | Bắt buộc |
| Ultimate | Bắt buộc | Bắt buộc |
| Stun | Bắt buộc | Bắt buộc |
| Hit Reaction | Bắt buộc | Bắt buộc |
| Victory | Bắt buộc | Bắt buộc |
| Defeat | Bắt buộc | Bắt buộc |
| Draw | Có thể dùng chung | Có thể dùng chung |
| Basic VFX | Bắt buộc | Bắt buộc |
| Ultimate VFX | Bắt buộc | Bắt buộc |
| Stun VFX | Bắt buộc | Bắt buộc |
| SFX | Tối thiểu | Đầy đủ |

## 9.2. Asset Naming Convention

Dùng tên thống nhất để code và animation team có thể tham chiếu ổn định.

```text
characters/
  akira/
    portrait/
      akira_portrait.webp
    select/
      akira_select.webp
    atlas/
      akira_battle_atlas.webp
      akira_battle_atlas.json
    animation/
      akira_idle
      akira_intro
      akira_basic_attack
      akira_ultimate
      akira_stun
      akira_hit_react
      akira_victory
      akira_defeat
    vfx/
      fire_slash
      phoenix_burst
      akira_stun_effect
    sfx/
      akira_attack.wav
      akira_ultimate.wav
      akira_stun.wav
      akira_victory.wav
```

Tên file là ví dụ quy ước. Cần dùng cùng một convention cho mọi nhân vật.

## 9.3. Duration Guideline

| Animation | Thời lượng mục tiêu |
|---|---:|
| Idle loop | 1.5–3.0 giây/loop |
| Intro | 1.0–1.5 giây |
| Basic Attack | 0.6–0.9 giây |
| Ultimate | 1.4–1.9 giây |
| Stun loop | 0.4–0.7 giây/loop, dừng theo server timer |
| Hit Reaction | 0.2–0.4 giây |
| Victory | 1.5–2.5 giây |
| Defeat | 1.0–2.0 giây |

Đây là target để sản xuất và cần kiểm tra trong game thực tế. Animation không được giữ input khóa.

## 9.4. Mobile Performance

- Ưu tiên sprite atlas và texture được tối ưu.
- Chỉ preload asset của nhân vật đã chọn và các asset battle dùng chung.
- Lazy-load artwork hoặc asset không cần thiết ở màn hình hiện tại.
- Giới hạn số particle đồng thời; tránh hiệu ứng full-screen liên tục.
- Dùng pooling cho particle/effect lặp lại.
- Mục tiêu 60 FPS trên thiết bị phù hợp; phải có fallback ổn định tối thiểu 30 FPS trên thiết bị yếu được hỗ trợ.
- Có tùy chọn Reduced Motion: giảm screen shake, flash, particle và camera zoom.
- Không dùng nhấp nháy cường độ cao hoặc chuỗi flash nhanh.

---

# 10. Technical Architecture

## 10.1. Trách nhiệm Backend

Backend chịu trách nhiệm:

- Cấp Character Catalog hợp lệ.
- Xác thực `characterId` được chọn.
- Khóa nhân vật trong trận.
- Xác thực Battle Event và skill trigger.
- Phát `BASIC_ATTACK_EVENT`, `ULTIMATE_ATTACK_EVENT`, `PLAYER_STUN_STARTED` và kết quả trận.
- Không tin dữ liệu animation hoặc VFX do client gửi.

Backend không cần phát nội dung frame-by-frame. Backend chỉ phát event logic và asset key đã được whitelist.

## 10.2. Trách nhiệm Client/Game Renderer

Client chịu trách nhiệm:

- Tải asset phù hợp với `characterId`.
- Ánh xạ `skillId` sang animation/VFX/SFX.
- Phát animation đúng state.
- Render impact, particles, camera effect và UI.
- Thực hiện fallback nếu asset không tải được.
- Không tự tính hoặc thay đổi kết quả trận.

## 10.3. WebSocket Event Contract

### `BASIC_ATTACK_EVENT`

```json
{
  "eventId": "evt_123",
  "battleId": "battle_456",
  "playerId": "player_01",
  "characterId": "akira",
  "skillId": "blazing_slash",
  "animationKey": "akira_basic_attack",
  "vfxKey": "fire_slash",
  "sfxKey": "akira_attack",
  "questionNumber": 4,
  "serverTimestamp": 1796550000000
}
```

### `ULTIMATE_ATTACK_EVENT`

```json
{
  "eventId": "evt_124",
  "battleId": "battle_456",
  "playerId": "player_01",
  "characterId": "akira",
  "skillId": "phoenix_burst",
  "animationKey": "akira_ultimate",
  "vfxKey": "phoenix_burst",
  "sfxKey": "akira_ultimate",
  "questionNumber": 6,
  "comboThreshold": 3,
  "serverTimestamp": 1796550010000
}
```

### `PLAYER_STUN_STARTED`

```json
{
  "eventId": "evt_125",
  "battleId": "battle_456",
  "playerId": "player_01",
  "characterId": "akira",
  "animationKey": "akira_stun",
  "vfxKey": "akira_stun_effect",
  "stunDurationMs": 3000,
  "serverTimestamp": 1796550020000
}
```

Các payload trên là ví dụ. Contract chính thức phải dùng timestamp, ID, enum và quy tắc deduplication thống nhất với Battle API.

## 10.4. Event Reliability

- Mỗi event có `eventId` duy nhất để client chống phát animation trùng.
- Client xử lý event theo `serverTimestamp` hoặc thứ tự sequence do server cung cấp.
- Server gửi state snapshot khi người chơi reconnect.
- Nếu thiếu event animation, client ưu tiên khôi phục trạng thái nhân vật mới nhất, không tự suy diễn kết quả trận.
- Kết quả trận và điểm số luôn được lấy từ server snapshot.

---

# 11. Database Design

## 11.1. `characters`

| Column | Type gợi ý | Mô tả |
|---|---|---|
| `id` | UUID hoặc BIGINT | Primary key nội bộ |
| `character_code` | VARCHAR(50) | Unique: `akira`, `yuna`... |
| `display_name` | VARCHAR(100) | Tên hiển thị |
| `title` | VARCHAR(100) | Danh hiệu |
| `element` | VARCHAR(20) | FIRE/ICE/WIND/LIGHT |
| `archetype` | VARCHAR(30) | Visual archetype |
| `short_bio` | TEXT | Mô tả ngắn |
| `portrait_asset_key` | VARCHAR(150) | Asset key |
| `select_asset_key` | VARCHAR(150) | Asset key |
| `animation_manifest_key` | VARCHAR(150) | Asset manifest |
| `vfx_manifest_key` | VARCHAR(150) | VFX manifest |
| `sfx_manifest_key` | VARCHAR(150) | SFX manifest |
| `is_playable` | BOOLEAN | Có thể chọn |
| `sort_order` | INT | Thứ tự hiển thị |
| `created_at` | TIMESTAMP | Ngày tạo |
| `updated_at` | TIMESTAMP | Ngày cập nhật |

## 11.2. `character_skills`

| Column | Type gợi ý | Mô tả |
|---|---|---|
| `id` | UUID hoặc BIGINT | Primary key |
| `character_id` | FK | Nhân vật sở hữu |
| `skill_code` | VARCHAR(80) | Unique skill code |
| `display_name` | VARCHAR(100) | Tên kỹ năng |
| `skill_type` | VARCHAR(20) | BASIC/ULTIMATE |
| `trigger_type` | VARCHAR(40) | CORRECT_ANSWER/THREE_CORRECT_STREAK |
| `animation_key` | VARCHAR(150) | Animation key |
| `vfx_key` | VARCHAR(150) | VFX key |
| `sfx_key` | VARCHAR(150) | SFX key |
| `duration_ms` | INT | Thời gian trình diễn |
| `is_active` | BOOLEAN | Có sử dụng |

## 11.3. `user_characters` — chỉ cần khi có hệ thống sở hữu/mở khóa

| Column | Type gợi ý | Mô tả |
|---|---|---|
| `user_id` | FK | Người dùng |
| `character_id` | FK | Nhân vật |
| `unlocked_at` | TIMESTAMP | Thời gian mở khóa |
| `unlock_source` | VARCHAR(30) | DEFAULT/ACHIEVEMENT/EVENT |

Ở MVP, nếu cả 4 nhân vật đều mở khóa mặc định cho mọi người chơi, có thể chưa cần tạo bảng này. Chỉ thêm khi có cơ chế sở hữu/mở khóa thực sự.

## 11.4. `battle_players`

Bảng này cần lưu `character_id` đã khóa cho từng người trong một trận để kết quả trận không bị ảnh hưởng nếu catalog thay đổi sau đó.

---

# 12. Security, Moderation và Age-Appropriate Design

- Chỉ cho phép chọn nhân vật có `is_playable = true` và được phép sử dụng bởi tài khoản.
- Không nhận `animationKey`, `vfxKey` tùy ý từ client trong request chọn nhân vật.
- Server ánh xạ `characterId` sang skill manifest hợp lệ.
- Không cung cấp chat tự do hoặc voice chat trong Character Select/Battle MVP.
- Nickname, avatar và biểu tượng cần có kiểm duyệt phù hợp đối tượng 10–18 tuổi.
- Không dùng trang phục mang tính sexualized hoặc nội dung bạo lực trực diện.
- Cosmetic không thay đổi battle rules.
- Tuân thủ các yêu cầu bảo vệ dữ liệu trẻ em và quy định dịch vụ trò chơi trực tuyến áp dụng tại thị trường phát hành.

---

# 13. Acceptance Criteria

Character System v1.0 được xem là đạt yêu cầu khi:

1. Character Catalog trả về đủ 4 nhân vật MVP và dữ liệu cần thiết.
2. Người chơi có thể xem portrait, artwork và thông tin nhân vật.
3. Người chơi có thể chọn và Lock In một nhân vật hợp lệ.
4. Server khóa `characterId` cho từng người trong trận.
5. Hai người được phép chọn cùng một nhân vật.
6. Mỗi câu đúng kích hoạt đúng một skill event.
7. Câu đúng thứ ba liên tiếp kích hoạt Ultimate thay cho Basic.
8. Sai/hết giờ kích hoạt Stun 3 giây và reset combo theo Battle System.
9. Đòn đánh của đối thủ chỉ tạo Hit Reaction, không khóa input hoặc gây penalty.
10. Animation và VFX đúng nhân vật, đúng skill và không che vùng câu hỏi/đáp án.
11. Animation không chặn việc mở câu tiếp theo.
12. Mất kết nối rồi reconnect không làm thay đổi nhân vật hoặc kết quả trận.
13. Asset lỗi có fallback; client không crash nếu thiếu VFX hoặc SFX phụ.
14. Các nhân vật không có chênh lệch chỉ số ảnh hưởng kết quả.
15. Reduced Motion giảm được hiệu ứng chuyển động mạnh.

---

# 14. Prototype Implementation Plan

## Sprint 1 — Character Data & Selection

- Tạo bảng/JSON catalog nhân vật.
- Tích hợp 2 nhân vật prototype.
- Thiết kế Character Select UI.
- Implement chọn nhân vật và Lock In.
- Persist `characterId` trong battle session.

## Sprint 2 — Animation State Machine

- Implement Idle, Intro, Basic Attack, Ultimate, Stun, Hit Reaction, Victory, Defeat.
- Tách Battle State khỏi Animation State.
- Implement animation priority và event queue.
- Kiểm tra animation không block input.

## Sprint 3 — Skill/VFX Integration

- Tạo Basic và Ultimate cho hai nhân vật prototype.
- Ánh xạ skill event từ server sang asset manifest.
- Tích hợp VFX/SFX và hit impact.
- Kiểm tra đồng bộ giữa hai client.

## Sprint 4 — Polish & Public MVP Roster

- Tối ưu mobile performance.
- Kiểm thử Reduced Motion.
- Hoàn thiện Victory/Defeat.
- Thêm Ren và Sora.
- QA asset loading, reconnect và lỗi animation.

---

# 15. Decisions và Open Questions

## Đã chốt trong Character System v1.0

- Character chỉ khác nhau về hình ảnh, skill presentation, animation, VFX và SFX.
- Mỗi nhân vật có Basic và Ultimate trong MVP.
- Ultimate kích hoạt ở câu đúng thứ ba liên tiếp và thay thế Basic của câu đó.
- Stun do trả lời sai/hết giờ khác hoàn toàn Hit Reaction do đối thủ tấn công.
- MVP có 4 nhân vật, prototype kỹ thuật bắt đầu với 2.
- Cho phép mirror match.
- Không có gacha hoặc pay-to-win.

## Cần chốt trước khi sản xuất asset hàng loạt

1. Art format cuối cùng: 2D sprite/skeletal hay 2.5D.
2. Battle camera: Side View hay camera cinematic có giới hạn.
3. Công cụ animation cuối cùng: sprite sheet, Spine 2D hay pipeline khác.
4. Character name/lore cuối cùng sau khi kiểm tra trùng tên và quyền sở hữu trí tuệ.
5. Kích thước canvas, safe area và target device cụ thể.

**Khuyến nghị mặc định cho prototype:** 2D anime, side-view, animation sprite/skeletal; chỉ dùng camera zoom nhẹ cho Ultimate; ưu tiên mobile-first và thiết kế responsive cho web.

---

# 16. Summary

Character System là lớp trình diễn và cá tính của Vocab Arena, được tích hợp với Battle System thông qua các event logic. Server quyết định câu trả lời, combo và skill trigger; client chịu trách nhiệm phát animation, VFX và SFX. Mỗi nhân vật có bộ Basic/Ultimate riêng nhưng không có lợi thế gameplay. Thiết kế này giúp nhóm phát triển mở rộng roster mà không phải viết lại Battle Engine, đồng thời giữ công bằng và phù hợp nhóm người chơi 10–18 tuổi.
