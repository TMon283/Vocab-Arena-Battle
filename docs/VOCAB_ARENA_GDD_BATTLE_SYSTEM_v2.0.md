# VOCAB ARENA — GAME DESIGN DOCUMENT
## Battle System v2.0 (web)

**Trạng thái:** ĐÃ DUYỆT  
**Phạm vi:** Multiplayer 1v1 và 2v2 Vocabulary Battle trên web (desktop + trình duyệt điện thoại)  
**Phiên bản:** 2.0  
**Ngày chốt:** 06/12/2026 (1v1, v1.0) · 16/12/2026 (2v2 + web, v2.0)  
**Quyết định liên quan:** [[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]] (phạm vi v2.0), [[ADR-019-2v2-battle|ADR-019]] (2v2), [[ADR-003-disconnect-and-abandonment|ADR-003]], [[ADR-010-question-timer-start|ADR-010]], [[ADR-012-completion-time-end-point|ADR-012]]

> **v2.0 giữ nguyên toàn bộ luật 1v1 của v1.0** (chương 1–11). Phần mới: chương 12 (2v2) và chương 13 (bố cục web). Nơi nào v1.0 viết "trận" mà không nói rõ chế độ, hiểu là luật chung cho cả 1v1 và 2v2, trừ số câu (1v1: 15, 2v2: 20 mỗi người) và cách tính kết quả (chương 6 cho 1v1, §12.3 cho 2v2).

> Đây là chương đặc tả Battle System độc lập để tích hợp vào GDD tổng thể. Các thông số có nhãn “mặc định” có thể được cân bằng lại sau playtest, nhưng không nên thay đổi tùy tiện giữa một trận đấu.

---

## 1. Tổng quan

### 1.1. Ý tưởng cốt lõi

Vocab Arena là game học từ vựng tiếng Anh kết hợp đối kháng phong cách anime. Trong trận 1v1, hai người chơi cùng làm một bộ câu hỏi trắc nghiệm về nghĩa của từ vựng. Mỗi câu trả lời đúng khiến nhân vật của người chơi thực hiện một đòn tấn công với animation, skill effect và VFX riêng. Trả lời sai hoặc hết giờ khiến nhân vật bị choáng trong 3 giây.

**Người chiến thắng là người trả lời đúng nhiều câu hơn trong bộ đề.** Tốc độ ảnh hưởng đến nhịp độ trận đấu và là tiêu chí phụ khi hai người có cùng số câu đúng; tốc độ không được cộng thêm điểm đúng.

### 1.2. Trải nghiệm mong muốn

- Người chơi cảm nhận mình đang tham gia một trận đấu anime, không chỉ làm bài trắc nghiệm.
- Kiến thức và độ chính xác là yếu tố quyết định kết quả.
- Trả lời nhanh giúp người chơi tấn công sớm và duy trì nhịp độ tốt.
- Mỗi nhân vật có phong cách tấn công, animation, âm thanh và VFX riêng.
- Hiệu ứng chiến đấu không được che khuất câu hỏi hoặc làm gián đoạn việc trả lời.

### 1.3. Phạm vi

- Chế độ multiplayer 1v1 (v1.0) và 2v2 (v2.0, chương 12).
- Hai người nhận cùng một bộ đề gồm 15 câu, theo cùng thứ tự.
- Mỗi người có bộ đếm thời gian và tiến trình câu hỏi độc lập.
- Mỗi câu có 4 đáp án lựa chọn.
- Hỗ trợ chiều dịch English → Vietnamese và Vietnamese → English; có thể chọn Mixed khi tạo phòng nếu bộ dữ liệu hỗ trợ.
- Nhân vật có Basic Attack và Ultimate Skill.
- Kết quả trận dựa trên số câu trả lời đúng; tổng thời gian hoàn thành là tiêu chí phụ khi hòa.

---

## 2. Cấu hình trận đấu mặc định

| Thuộc tính | Giá trị v1.0 |
|---|---|
| Chế độ | Real-time Quiz Battle 1v1 |
| Số câu mỗi trận | 15 |
| Loại câu hỏi | Multiple Choice |
| Số phương án | 4 |
| Thời gian tối đa mỗi câu | 12 giây mặc định |
| Thời gian phạt khi sai/hết giờ | 3 giây Stun |
| Điểm cho câu đúng | +1 câu đúng |
| Điểm cho câu sai/hết giờ | 0 |
| Combo kích hoạt Ultimate | 3 câu đúng liên tiếp |
| Điều kiện thắng chính | Số câu đúng cao hơn |
| Tie-break | Tổng thời gian hoàn thành thấp hơn |
| Hòa | Số câu đúng và tổng thời gian hoàn thành bằng nhau |

**Lưu ý cân bằng:** 12 giây là giá trị mặc định ban đầu. Có thể điều chỉnh bằng cấu hình game sau playtest. Không thay đổi giới hạn thời gian giữa chừng trong cùng một trận.

---

## 3. Quy trình trận đấu

1. Hai người chơi vào cùng phòng và xác nhận sẵn sàng.
2. Máy chủ khóa cấu hình trận, nhân vật và bộ đề.
3. Máy chủ chọn 15 câu hợp lệ, tạo thứ tự chung và gửi dữ liệu cần thiết cho hai client.
4. Hai người cùng nhận tín hiệu bắt đầu trận.
5. Mỗi người trả lời câu hỏi theo tiến trình riêng; không phải chờ đối thủ trả lời xong.
6. Máy chủ xác thực từng đáp án và phát sự kiện chiến đấu tương ứng.
7. Người chơi hoàn thành đủ 15 câu sẽ chuyển sang trạng thái chờ kết quả; không được tiếp tục trả lời hoặc tấn công.
8. Khi cả hai hoàn thành bộ đề, máy chủ tính kết quả và công bố người thắng, người thua hoặc hòa.
9. Màn hình kết quả hiển thị thống kê học tập và danh sách từ cần ôn tập.

### 3.1. Bộ đề chung, tiến trình độc lập

- Hai người dùng cùng 15 câu hỏi và cùng thứ tự câu hỏi để bảo đảm tính so sánh.
- Mỗi người có đồng hồ, trạng thái trả lời và số câu hiện tại riêng.
- Người trả lời nhanh có thể ở câu 8 trong khi đối thủ vẫn đang ở câu 6.
- Không chờ đối thủ mới được chuyển câu.
- Có thể xáo trộn thứ tự 4 phương án riêng cho từng người, nhưng nội dung câu hỏi và đáp án đúng phải giống nhau.
- Một câu hỏi chỉ được ghi nhận một lần cho mỗi người.

---

## 4. Quy tắc trả lời câu hỏi

### 4.1. Trả lời đúng

- Máy chủ xác thực đáp án đúng.
- Người chơi được cộng 1 vào `correctCount`.
- Bộ đếm thời gian của câu hiện tại dừng.
- Chuỗi trả lời đúng (`correctStreak`) tăng 1.
- Nhân vật lập tức phát đòn Basic Attack, trừ khi câu trả lời đó kích hoạt Ultimate.
- Câu tiếp theo được mở ngay khi hệ thống đã ghi nhận câu trả lời; không phải đợi animation tấn công kết thúc.

### 4.2. Trả lời sai

- Máy chủ ghi nhận câu sai; `correctCount` không tăng.
- `correctStreak` được đặt lại về 0.
- Không phát đòn tấn công.
- Nhân vật phát animation bị trúng đòn/choáng (`Stun` hoặc `Hit-Stun`) kèm VFX phù hợp.
- Người chơi bị khóa thao tác trả lời trong 3 giây.
- Sau khi hết 3 giây, câu tiếp theo tự động xuất hiện.
- Hiển thị đáp án đúng và nghĩa của từ để hỗ trợ học tập.

### 4.3. Hết thời gian

- Nếu người chơi không gửi đáp án hợp lệ trước deadline 12 giây, máy chủ ghi nhận câu đó là sai.
- Áp dụng cùng quy tắc như trả lời sai: không có điểm, reset combo và chịu Stun 3 giây.
- Hiển thị đáp án đúng sau khi hết thời gian.

### 4.4. Khóa thao tác

Trong thời gian Stun 3 giây, người chơi không thể gửi đáp án cho câu tiếp theo. Client phải hiển thị thời gian còn lại và trạng thái nhân vật bị choáng. Máy chủ là nguồn xác thực thời điểm hết Stun; client countdown chỉ có vai trò hiển thị.

---

## 5. Combat và Character Skill System

### 5.1. Basic Attack

Mỗi câu trả lời đúng kích hoạt một đòn tấn công cơ bản của nhân vật đang sử dụng.

- Mỗi nhân vật có animation Basic Attack riêng.
- Mỗi nhân vật có VFX, màu sắc, âm thanh và hiệu ứng va chạm riêng.
- Đòn đánh được đồng bộ tới cả hai người chơi.
- Đòn đánh là biểu hiện trực quan của câu trả lời đúng, không làm thay đổi số câu đúng hoặc kết quả thắng thua.

### 5.2. Ultimate Skill

- Khi người chơi trả lời đúng 3 câu liên tiếp, câu đúng thứ ba kích hoạt Ultimate Skill.
- Ultimate thay thế Basic Attack của câu đó; không cộng thêm một đòn đánh thứ hai cho cùng câu trả lời.
- Sau khi Ultimate được kích hoạt, `correctStreak` được đặt lại về 0 để bắt đầu chuỗi mới.
- Nếu người chơi trả lời sai hoặc hết giờ trước khi đạt 3 câu liên tiếp, chuỗi bị reset.
- Vì vậy, một chuỗi trả lời đúng liên tục có thể kích hoạt Ultimate ở mỗi mốc 3 câu đúng liên tiếp.

### 5.3. Công bằng giữa các nhân vật

- Tất cả nhân vật có cùng giá trị chiến đấu về mặt gameplay.
- Nhân vật không được tạo thêm điểm đúng, giảm thời gian câu hỏi, giảm Stun hoặc tăng lợi thế chiến thắng.
- Nhân vật chỉ khác nhau ở thiết kế, phong cách tấn công, animation, VFX, âm thanh và cách thể hiện Ultimate.
- Độ hiếm, giá mở khóa hoặc hình thức sở hữu nhân vật không được tạo lợi thế thi đấu.

### 5.4. Không dùng HP/KO để xác định kết quả

Trong Battle System v1.0:

- Không có điều kiện thắng dựa trên HP về 0.
- Không loại người chơi khỏi trận bằng sát thương.
- Không kết thúc trận ngay khi một nhân vật nhận nhiều đòn hơn.
- Có thể dùng hit reaction, impact effect, camera shake nhẹ và hiệu ứng va chạm để tăng cảm giác chiến đấu, nhưng đây chỉ là trình diễn hình ảnh.
- Kết quả chính thức luôn dựa trên số câu trả lời đúng trong bộ đề.

---

## 6. Luật tính điểm và xác định người chiến thắng

### 6.1. Điểm chính

`correctCount` là số câu trả lời đúng của người chơi trong tổng 15 câu. Mỗi câu đúng tương đương 1 điểm. Câu sai hoặc hết giờ tương đương 0 điểm.

### 6.2. Tie-break

Nếu hai người có cùng `correctCount`, người có `completionTime` thấp hơn sẽ chiến thắng.

`completionTime` được tính từ thời điểm máy chủ bắt đầu trận đến thời điểm máy chủ ghi nhận câu trả lời cuối cùng của người chơi, bao gồm cả thời gian Stun 3 giây phát sinh từ các câu sai/hết giờ **trước câu cuối**. Nếu câu cuối sai/hết giờ, 3 giây Stun sau câu đó **không** được cộng ([[ADR-012-completion-time-end-point|ADR-012]]).

Nếu hai người có cùng số câu đúng và `completionTime` bằng nhau theo độ chính xác tính toán của máy chủ, kết quả là hòa.

### 6.3. Thứ tự so sánh kết quả

1. So sánh `correctCount` giảm dần.
2. Nếu bằng nhau, so sánh `completionTime` tăng dần.
3. Nếu cả hai bằng nhau, công bố hòa.

**Tốc độ không cộng thêm điểm đúng.** Không dùng tốc độ để thay thế hoặc vượt qua số câu trả lời đúng.

---

## 7. Battle UI/UX

Màn hình chiến đấu cần có các thành phần:

- Thông tin nickname và nhân vật của hai người chơi.
- Số câu đúng hiện tại của mỗi người.
- Tiến độ câu hỏi của từng người (ví dụ: 8/15 và 6/15).
- Chuỗi trả lời đúng và trạng thái Ultimate Charge/Ready.
- Câu hỏi, 4 phương án và đồng hồ đếm ngược của người chơi hiện tại.
- Trạng thái Stun và countdown 3 giây khi trả lời sai/hết giờ.
- Khu vực Battle Arena hiển thị nhân vật, animation và VFX.
- Trạng thái đối thủ: đang trả lời, đang bị Stun, đã hoàn thành bộ đề hoặc đang chờ kết quả.

### 7.1. Nguyên tắc animation

- Animation và VFX không được khóa hoặc che khuất câu hỏi kế tiếp.
- Gameplay input và animation phải chạy độc lập.
- Nếu nhiều sự kiện tấn công đến liên tiếp, client dùng hàng đợi hiệu ứng hoặc cơ chế ưu tiên animation để không bỏ mất trạng thái chiến đấu.
- Hiệu ứng Ultimate có thể nổi bật hơn Basic Attack nhưng cần giới hạn thời lượng trình diễn.
- Hỗ trợ tùy chọn Reduced Motion để giảm rung màn hình, nhấp nháy và hiệu ứng chuyển động mạnh.
- Không sử dụng hiệu ứng bạo lực trực diện, máu me hoặc hình ảnh gây khó chịu; đối tượng mục tiêu gồm người dùng 10–18 tuổi.

---

## 8. Server Authority và đồng bộ Multiplayer

### 8.1. Nguyên tắc bắt buộc

Máy chủ là nguồn dữ liệu có thẩm quyền đối với:

- Bộ câu hỏi và đáp án đúng.
- Thời điểm bắt đầu/kết thúc mỗi câu.
- Tính hợp lệ của câu trả lời.
- `correctCount` và `correctStreak`.
- Thời gian Stun.
- Sự kiện Basic Attack/Ultimate.
- Thời gian hoàn thành và kết quả cuối trận.

Client không được tự quyết định đáp án đúng, số điểm, sát thương hoặc người chiến thắng.

### 8.2. Luồng xử lý câu trả lời

1. Client gửi `answerId`, `questionId` và mã trận.
2. Server kiểm tra người chơi có thuộc trận hay không.
3. Server kiểm tra câu hỏi có đang mở cho người chơi đó không.
4. Server kiểm tra deadline và người chơi có đang trong trạng thái Stun không.
5. Server xác thực đáp án.
6. Server cập nhật điểm, chuỗi đúng, trạng thái thời gian và trạng thái câu hỏi.
7. Server phát kết quả riêng cho người chơi và combat event tới cả hai client.
8. Server mở câu tiếp theo cho người chơi sau khi hoàn tất quy tắc chuyển câu.

### 8.3. Sự kiện realtime đề xuất

| Event | Mục đích |
|---|---|
| `BATTLE_STARTED` | Bắt đầu trận và đồng bộ cấu hình |
| `PLAYER_PROGRESS_UPDATED` | Cập nhật tiến độ câu hỏi và số câu đúng |
| `QUESTION_STARTED` | Mở câu hỏi cho một người chơi |
| `ANSWER_SUBMITTED` | Client gửi lựa chọn |
| `ANSWER_RESULT` | Server trả kết quả đúng/sai/hết giờ |
| `PLAYER_STUN_STARTED` | Bắt đầu Stun 3 giây |
| `PLAYER_STUN_ENDED` | Kết thúc Stun |
| `BASIC_ATTACK_EVENT` | Phát Basic Attack |
| `ULTIMATE_ATTACK_EVENT` | Phát Ultimate |
| `PLAYER_COMPLETED` | Người chơi đã hoàn thành 15 câu |
| `BATTLE_RESULT` | Công bố kết quả trận |

Tên event có thể điều chỉnh khi thiết kế API/WebSocket contract, nhưng ý nghĩa nghiệp vụ phải được giữ nguyên.

---

## 9. Dữ liệu kết quả trận đấu

Mỗi người chơi cần lưu tối thiểu:

- `playerId`
- `characterId`
- `correctCount`
- `wrongCount`
- `timeoutCount`
- `completionTimeMs`
- `averageAnswerTimeMs`
- `longestCorrectStreak`
- `ultimateCount`
- `completedAt`

Lịch sử từng câu nên lưu:

- `questionId`
- `selectedOptionId`
- `isCorrect`
- `answerTimeMs`
- `wasTimeout`
- `stunAppliedMs`

Dữ liệu này phục vụ màn hình tổng kết, phân tích từ vựng còn yếu và hệ thống ôn tập sau trận.

---

## 10. Màn hình kết quả

Sau khi cả hai người hoàn thành bộ đề, hiển thị:

- Người chiến thắng hoặc kết quả hòa.
- Nhân vật và Victory/Defeat Animation tương ứng.
- Số câu đúng trên tổng 15 câu.
- Số câu sai và số câu hết giờ.
- Tổng thời gian hoàn thành.
- Tỷ lệ chính xác.
- Số Basic Attack và Ultimate đã kích hoạt.
- Danh sách từ trả lời sai/hết giờ.
- Nút Rematch và nút Review Vocabulary.

Màn hình kết quả phải nhấn mạnh tiến bộ học tập, không chỉ thắng/thua.

---

## 11. Acceptance Criteria — Điều kiện nghiệm thu 1v1 (giữ nguyên từ v1.0)

1. Hai người chơi trong cùng trận nhận cùng 15 câu và cùng thứ tự câu hỏi.
2. Mỗi người có tiến trình và bộ đếm thời gian độc lập; người chơi nhanh không phải đợi người còn lại.
3. Mỗi câu có đúng 4 lựa chọn và chỉ có một đáp án được hệ thống xác định là đúng trong ngữ cảnh câu hỏi.
4. Đáp án đúng làm tăng `correctCount` đúng 1 và phát Basic Attack, ngoại trừ câu kích hoạt Ultimate.
5. Ba câu đúng liên tiếp kích hoạt một Ultimate; sau khi kích hoạt, chuỗi được reset.
6. Đáp án sai không tăng điểm, reset chuỗi đúng và áp dụng Stun đủ 3 giây.
7. Hết 12 giây không trả lời được ghi nhận là timeout, xử lý như câu sai và áp dụng Stun 3 giây.
8. Người chơi không thể gửi đáp án trong thời gian Stun hoặc gửi lại đáp án cho một câu đã được ghi nhận.
9. Animation/VFX không chặn việc hiển thị và trả lời câu hỏi tiếp theo.
10. Máy chủ tự tính kết quả; client không thể tự sửa điểm hoặc kết quả trận.
11. Người có `correctCount` cao hơn thắng bất kể đối thủ trả lời nhanh hơn.
12. Khi `correctCount` bằng nhau, người có `completionTimeMs` thấp hơn thắng; nếu bằng nhau thì hòa.
13. Không có nhân vật nào được lợi thế về điểm, thời gian, Stun hoặc điều kiện thắng nhờ độ hiếm hay giá mở khóa.
14. Trận đấu kết thúc và công bố kết quả sau khi cả hai người chơi hoàn thành bộ đề.
15. Từ trả lời sai/hết giờ được lưu để người chơi có thể ôn tập sau trận.

---

## 12. Chế độ 2v2 (v2.0)

Nguồn: [[ADR-019-2v2-battle|ADR-019]]. Mọi luật ở chương 4–5 và 8 áp dụng **cho từng người chơi**; chương này chỉ ghi phần khác 1v1.

### 12.1. Cấu hình

| Thuộc tính | 2v2 |
|---|---|
| Số người | 4, chia 2 đội × 2 người |
| Số câu | **20 câu cho mỗi người** — cả 4 người nhận cùng 20 câu, cùng thứ tự |
| Lượt trả lời | 80 (4 × 20) |
| Điểm đội tối đa | **40** (2 × 20) |
| Phương án / thời gian | 4 phương án, 12 giây cố định mỗi câu |
| Đúng | +1 cho đội của người trả lời; phát Basic/Ultimate của nhân vật người đó |
| Sai / hết giờ | 0 điểm; reset chuỗi **của người đó**; Stun 3 giây **chỉ người đó** |
| Combo | Mỗi người có `correctStreak` riêng; đồng đội không cộng chuỗi cho nhau |

**Luật quan trọng:** hai đồng đội **không** chia nhau bộ 20 câu. Mỗi người làm đủ 20 câu.

### 12.2. Phòng, chia đội, tiến trình

- Phòng 2v2 có 4 chỗ; vào bằng mã phòng như 1v1 ([[ADR-004-room-lifecycle|ADR-004]]); cần đăng nhập.
- **Chủ phòng xếp người vào Đội A / Đội B** trong sảnh; máy chủ bắt buộc đúng 2 người/đội; đội bị khóa khi trận bắt đầu.
- Cả 4 người chọn và Lock In nhân vật độc lập; được chọn trùng (kể cả cùng đội).
- Mỗi người có đồng hồ, câu hiện tại, điểm, chuỗi và Stun riêng. Người ở câu 15 trong khi người khác ở câu 10 là bình thường. Không ai phải chờ ai.
- Người làm xong 20 câu chuyển sang trạng thái chờ; không trả lời hay tấn công thêm.
- Trận chỉ có kết quả khi **cả 4 người** đã hoàn thành.

### 12.3. Tính kết quả

1. `điểm đội = correctCount(thành viên 1) + correctCount(thành viên 2)`, tối đa 40. Đội cao điểm hơn thắng.
2. Nếu bằng điểm: `teamCompletionTimeMs = max(completionTimeMs của 2 thành viên)`; đội có giá trị **thấp hơn** thắng. `completionTimeMs` của từng người dừng ở câu 20 theo [[ADR-012-completion-time-end-point|ADR-012]].
3. Nếu vẫn bằng nhau: **hòa**.

Máy chủ tính điểm đội từ các câu trả lời đã ghi nhận. Client chỉ hiển thị. Kết quả đội không che kết quả học tập cá nhân: mỗi người vẫn có thống kê và danh sách từ cần ôn riêng.

### 12.4. Mục tiêu đòn đánh (chỉ là hình ảnh)

- Mỗi câu đúng phát đòn của nhân vật người trả lời, nhắm vào một nhân vật đội kia.
- Mục tiêu xoay vòng (round-robin) cố định giữa 2 đối thủ, tính từ thứ tự đòn đánh của đội tấn công.
- Mục tiêu **không** trừ điểm, không đổi đồng hồ, không gây Stun, không khóa thao tác, không ảnh hưởng kết quả. Người bị nhắm chỉ có Hit Reaction.

### 12.5. Mất kết nối và chủ phòng

- Mất kết nối giữa trận: **đúng chính sách 1v1** của [[ADR-003-disconnect-and-abandonment|ADR-003]] — đồng hồ chạy tiếp, câu bỏ lỡ tự hết giờ, không xử thua, không có nút rời trận. Trận dài tối đa ≈ 20 × (12 + 3) giây = 5 phút.
- Đóng hoặc chuyển tab trình duyệt = mất kết nối. Quay lại thì nhận snapshot và làm tiếp từ câu hiện tại; câu đã trả lời không bị tính hai lần.
- Chủ phòng rời sảnh trước trận: chuyển quyền chủ theo [[ADR-004-room-lifecycle|ADR-004]]. Trong trận, chủ phòng không có quyền gì với điểm số.

### 12.6. Dữ liệu kết quả 2v2

Ngoài dữ liệu ở chương 9 cho từng người (`questionsTotal` = 20): `teamId` của mỗi người, điểm từng đội, `teamCompletionTimeMs`, đội thắng hoặc hòa, ảnh chụp cách chia đội.

### 12.7. Điều kiện nghiệm thu 2v2

1. Đúng 4 người, 2 đội × 2.
2. Cả 4 nhận cùng 20 câu, cùng thứ tự; mỗi người làm đủ 20 câu độc lập.
3. Điểm đội = tổng câu đúng 2 thành viên, tối đa 40.
4. Sai/hết giờ chỉ Stun và reset chuỗi của người đó.
5. Chuỗi và Ultimate của 4 người độc lập.
6. Hòa điểm → so `max` completion time; bằng nhau → hòa.
7. Mục tiêu đòn đánh không ảnh hưởng gameplay.
8. Reconnect khôi phục đủ 4 tiến trình và điểm đội, không tính trùng.
9. Kiểm thử tối thiểu: 40–0, 21–19, 20–20 phân định bằng thời gian, hòa tuyệt đối; 4 người khác tốc độ; một người xong trong khi đồng đội ở câu 12/20; một người hết giờ khi 3 người kia đúng.

---

## 13. Bố cục web (v2.0)

Một ứng dụng Next.js, responsive; **không dùng Phaser/canvas** — nhân vật là sprite sheet chạy bằng CSS ([[ADR-020-roster-and-art-pipeline|ADR-020]]).

- **Desktop:** arena bên cạnh khu câu hỏi.
- **Điện thoại:** xếp dọc — arena ở trên, câu hỏi + 4 đáp án ở dưới. Không thu nhỏ bố cục desktop; nút đáp án to và nằm trong tầm ngón cái.
- **2v2:** 4 nhân vật xếp 2 hàng/2 cột theo đội; điểm đội là số chính, điểm và tiến độ từng người hiển thị gọn. Phân biệt đội không chỉ bằng màu.
- **Phím tắt 1–4** chọn đáp án trên desktop; có focus rõ ràng.
- Hiệu ứng không bao giờ che câu hỏi, đáp án, đồng hồ hoặc Stun countdown.
- Reduced Motion giảm rung, nhấp nháy, phóng to và mật độ hạt.
- Không có xử lý "app chạy nền": chuyển/đóng tab là mất kết nối (§12.5).

---

## 14. Ngoài phạm vi v2.0

Các hạng mục sau chưa thuộc Battle System v2.0:

- Trận nhiều hơn 4 người, hoặc đội khác 2 người.
- Survival, giải đấu, chế độ khán giả.
- Ghép trận ngẫu nhiên toàn hệ thống.
- Chat tự do hoặc voice chat trong trận.
- HP/KO là điều kiện chiến thắng.
- Sát thương hoặc chỉ số nhân vật ảnh hưởng đến kết quả.
- Nhân vật trả phí có lợi thế gameplay.
- Kỹ năng có thể làm thay đổi đáp án, đồng hồ hoặc thời gian Stun của đối thủ.

- 2v2 chia đôi bộ câu (mỗi người 10 câu) hoặc 20 câu cho cả đội.
- Nút "rời trận"/xử thua khi mất kết nối ([[ADR-003-disconnect-and-abandonment|ADR-003]]).

---

## 15. Ghi chú cần kiểm chứng qua Playtest

Các thông số sau được chốt làm mặc định cho v1.0 nhưng cần đo lường trong thử nghiệm:

- 12 giây cho mỗi câu có phù hợp với từng cấp độ từ vựng hay không.
- Stun 3 giây có đủ tạo hậu quả nhưng không gây ức chế hay không.
- Bộ đề 15 câu có tạo thời lượng trận hợp lý hay không.
- Ultimate sau 3 câu đúng liên tiếp có xuất hiện quá thường xuyên hay không.
- Độ dài animation có làm giảm khả năng đọc câu tiếp theo hay không.
- Chênh lệch mạng, thiết bị và độ trễ có ảnh hưởng công bằng khi so sánh thời gian hoàn thành hay không.
- 2v2: trận 20 câu (tối đa ≈ 5 phút) có quá dài với học sinh 10–12 tuổi không; 4 nhân vật trên màn hình điện thoại có đọc được không.

Không điều chỉnh luật giữa trận. Mọi thay đổi sau playtest phải được ghi thành phiên bản GDD mới.

---

## 16. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi |
|---|---|---|
| 1.0 | 06/12/2026 | Battle 1v1: 15 câu, 12 s, combo 3 → Ultimate, Stun 3 s, thắng theo số câu đúng, tie-break thời gian hoàn thành |
| 2.0 | 16/12/2026 | Thêm 2v2 (chương 12, [[ADR-019-2v2-battle\|ADR-019]]) và bố cục web responsive (chương 13). Ghi rõ điểm dừng completion time theo [[ADR-012-completion-time-end-point\|ADR-012]]. Không đổi luật 1v1. Đổi tên file `_v1.0` → `_v2.0` ([[ADR-018-web-v2-scope-and-source-of-truth\|ADR-018]]) |
