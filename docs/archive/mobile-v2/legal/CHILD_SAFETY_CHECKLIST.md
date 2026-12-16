# Checklist an toàn trẻ em và dữ liệu cá nhân (ADR-MOB-010)

> Đây là danh sách điểm cần người có chuyên môn pháp lý rà soát. Không phải tư vấn pháp lý. Trạng thái: **chờ rà soát**. Không phát APK cho học sinh trước khi mục "Kết luận" được điền.

## 1. Dữ liệu app thu thập (MVP)

| Dữ liệu | Mục đích | Lưu ở đâu | Ghi chú |
|---|---|---|---|
| Username | Đăng nhập | Server | Không yêu cầu tên thật |
| Mật khẩu (băm) | Đăng nhập | Server | Không lưu dạng rõ |
| Nickname, avatar có sẵn | Hiển thị trong phòng đấu | Server | Từ chối nickname giống SĐT/email/URL (SAFE-021) |
| Lịch sử luyện tập, flashcard | Học tập | Máy (khách), server (tài khoản) | Khách chỉ lưu trên máy |
| Kết quả trận đấu | Hiển thị kết quả, ôn từ sai | Server | |
| Log kỹ thuật | Vận hành | Server | Không chứa token, mật khẩu |

Không thu thập: email, số điện thoại, ngày sinh đầy đủ, trường học, vị trí, danh bạ, ảnh/giọng nói.

## 2. Câu hỏi cần người rà soát trả lời

- [ ] Quy định hiện hành của Việt Nam về bảo vệ dữ liệu cá nhân áp dụng thế nào cho học sinh 10–18 tuổi dùng app miễn phí do trung tâm phân phối qua APK?
- [ ] Cần sự đồng ý của cha mẹ/người giám hộ ở độ tuổi nào, dưới hình thức nào? Xác nhận qua trung tâm/giáo viên có đủ không?
- [ ] Tính năng đấu phòng riêng (không chat, chỉ nickname) có làm app thuộc diện trò chơi điện tử cần giấy phép không?
- [ ] Thời hạn lưu trữ dữ liệu học tập và log; cách xử lý yêu cầu xoá tài khoản (IDENT-014, IDENT-015, SAFE-019).
- [ ] Thông báo quyền riêng tư cần hiển thị gì, ở đâu, bằng ngôn ngữ phù hợp với trẻ.
- [ ] Giáo viên/admin cấp lại mật khẩu (ADR-MOB-018) có cần thêm kiểm soát nào không.

## 3. Biện pháp đã có trong thiết kế

- Không chat chữ/giọng; phòng chỉ vào bằng mã, mã hết hạn và giới hạn số lần đoán.
- Nickname + avatar có sẵn; không hiển thị tên thật.
- Form báo cáo vi phạm, người bị báo cáo không biết ai báo cáo (SAFE-016).
- Nội dung LLM phải được người duyệt trước khi xuất bản.
- Không quảng cáo, không mua bán trong app, không gacha.
- Giảm chuyển động, tắt âm thanh độc lập.

## 4. Kết luận rà soát

| Người rà soát | Ngày | Kết luận | Việc phải làm trước khi phát hành |
|---|---|---|---|
| | | | |
