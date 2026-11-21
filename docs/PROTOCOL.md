# REST và WebSocket

## REST

REST dùng HTTP/JSON, tiền tố `/api`. Các endpoint ngoài health/register/login và ảnh `/api/avatars/{filename}` cần `Authorization: Bearer <JWT>`. JWT không được đưa vào URL WebSocket. ADMIN không được gọi các API phòng, trận, giải hoặc lệnh chơi qua WebSocket; vẫn xem được xếp hạng và quản lý hồ sơ.

| Method | Path | Nội dung |
|---|---|---|
| GET | /api/health | Health server |
| POST | /api/auth/register | username, email, password, displayName → token, user |
| POST | /api/auth/login | username, password → token, user |
| POST | /api/auth/ws-ticket | Vé một lần hạn 30 giây |
| GET, PUT | /api/me | Hồ sơ/thống kê; PUT displayName, giữ nguyên ảnh |
| POST | /api/me/password | currentPassword, newPassword, confirmPassword; thu hồi JWT/vé cũ, đăng nhập lại |
| POST | /api/me/avatar | multipart/form-data, trường file; PNG/JPEG tối đa 2 MB |
| GET | /api/avatars/{filename} | Ảnh PNG đã chuẩn hóa; không yêu cầu JWT |
| GET | /api/state | Bản chụp user, stats, room, queue, game, result |
| POST | /api/rooms | mode CLASSIC/SPEED |
| POST | /api/rooms/join | code |
| POST | /api/rooms/leave | Rời phòng chờ |
| GET | /api/rankings | Top 50 theo Elo |
| GET | /api/matches | 50 trận gần nhất của mình |
| GET | /api/matches/{id} | Chi tiết của người tham gia; chỉ công bố lời giải sau kết thúc |
| GET, POST | /api/tournaments | Danh sách; tạo với name, capacity 4/8 |
| POST | /api/tournaments/join | code |
| GET | /api/tournaments/{id} | Thành viên, nhánh, nhà vô địch |
| POST | /api/tournaments/{id}/start | Chủ giải bắt đầu khi đủ điều kiện |
| POST | /api/tournaments/{id}/cancel | Chủ giải hủy khi trạng thái CHO; xóa giải cùng danh sách đăng ký |
| POST | /api/tournaments/{id}/leave | Thành viên không phải chủ giải rời khi trạng thái CHO |
| GET | /api/admin/stats | Thống kê (ADMIN) |
| GET | /api/admin/users | Phân trang; page, size, id, role, status, search (ADMIN) |
| PUT | /api/admin/users/{id}/status | status HOAT_DONG/KHOA (ADMIN) |
| GET, POST | /api/admin/questions | GET phân trang theo page, size, id, difficulty, status, search; POST tạo đề (ADMIN) |
| PUT, DELETE | /api/admin/questions/{id} | Sửa/ẩn đề (ADMIN) |

HTTP lỗi trả `{ "message": "..." }`: 400 dữ liệu/luật, 401 phiên không hợp lệ, 403 thiếu quyền, 404 không tìm thấy, 409 ràng buộc, 429 auth rate limit. Không trả stack trace cho Client.

Ảnh quá giới hạn trả 413. Khi gửi FormData bằng fetch, không tự đặt Content-Type: trình duyệt phải tạo boundary multipart. API đổi mật khẩu chỉ thay đổi chính tài khoản được JWT xác thực; không nhận userId từ Client. JWT và vé WS mang authVersion, so với phiên hiện tại ở database; đổi mật khẩu tăng phiên và đóng kết nối.

## Phân trang quản trị

`page` bắt đầu từ 0; `size` nhận 10, 25, 50, 100 hoặc 0 (tất cả), mặc định 25. `id` là số dương và tìm chính xác. Câu hỏi nhận difficulty=DE/TRUNG_BINH/KHO, status=DANG_DUNG/TAM_AN; người dùng nhận role=USER/ADMIN, status=HOAT_DONG/KHOA. Để trống bộ lọc nghĩa là không giới hạn theo trường đó. `search` tối đa 120 ký tự, tìm chuỗi trong nội dung hoặc tên/tài khoản; `%`/`_` được tìm như ký tự thật, không phải wildcard người dùng.

Response hai danh sách có cùng cấu trúc:

```json
{"items":[],"number":0,"size":25,"totalElements":0,"totalPages":0,"first":true,"last":true}
```

Sắp xếp ID giảm dần; sau khi lọc/cập nhật, trang vượt phạm vi được đưa về trang cuối hợp lệ. size=0 trả toàn bộ kết quả phù hợp; không còn giới hạn cứng 600 câu hoặc 200 tài khoản. Các con số trong ví dụ chỉ minh họa định dạng.

## WebSocket

1. Lấy vé bằng POST /api/auth/ws-ticket có JWT header.
2. Kết nối `ws://localhost:5173/ws?ticket=<vé>`; Vite proxy về backend.
3. Server tiêu thụ vé và gắn userId đã xác thực. Kiểm tra Origin theo ALLOWED_ORIGINS.
4. Kết nối mới tiếp quản quyền điều khiển của cùng tài khoản; tab cũ nhận SESSION_REPLACED rồi close 4001.

Client gửi JSON có trường type; mọi userId Client tự khai báo đều không dùng làm danh tính.

```json
{"type":"SAN_SANG","ready":true}
```

```json
{"type":"BAT_DAU_TRAN"}
```

```json
{"type":"GUI_DAP_AN","matchId":1001,"matchQuestionId":23,"optionId":"B"}
```

`matchQuestionId` là `cau_hoi_tran.ma_cau_hoi_tran`, không phải mã ngân hàng. Các mã trên chỉ minh họa cấu trúc, không phải dữ liệu cố định của chương trình.

Các lệnh khác: GET_STATE, TIM_TRAN, TIM_TRAN_NGAU_NHIEN, HUY_TIM_TRAN, BO_CUOC, CLEAR_RESULT. PING có clientTime epoch millis, Server trả PONG có cùng clientTime và serverTime.

### Ghép trận

- `{"type":"TIM_TRAN"}`: ghép Đối kháng tính Elo, giữ tương thích Client cũ; có thể gửi mode=CLASSIC/SPEED.
- `{"type":"TIM_TRAN_NGAU_NHIEN","mode":"CLASSIC"}`: Đối kháng ngẫu nhiên (XEP_HANG), ưu tiên Elo gần nhau.
- `{"type":"TIM_TRAN_NGAU_NHIEN","mode":"SPEED"}`: Đấu tốc độ ngẫu nhiên (XEP_HANG), ưu tiên Elo gần nhau.
- `{"type":"HUY_TIM_TRAN"}`: rời hàng chờ hiện tại.

Hai hàng chờ tách theo chế độ CLASSIC/SPEED, tất cả trận ghép tự động đều là XEP_HANG và dùng chung Elo. Hai lệnh tìm trận đi vào cùng hàng chờ khi cùng chế độ. Phạm vi Elo bắt đầu ±100, mở rộng thêm 50 mỗi 10 giây, tối đa ±400; phải phù hợp phạm vi của cả hai người. Mỗi tài khoản chỉ ở một hàng chờ; phải rời phòng riêng và kết thúc trận hiện tại trước khi tìm trận. Mất kết nối sẽ rời hàng chờ. Khi đủ hai người trực tuyến phù hợp, trận bắt đầu tự động, không cần bước sẵn sàng. ADMIN không được tham gia hàng chờ.

Phòng tự tạo/nhập mã luôn là THUONG; giải đấu luôn là GIAI_DAU. Hai loại này vẫn lưu điểm trong trận và lịch sử nhưng không cập nhật Elo. Chỉ XEP_HANG có trạng thái KET_THUC mới cập nhật Elo (kể cả bỏ cuộc hợp lệ). HUY/GIAN_DOAN không cập nhật Elo. Không tính lại Elo cho các trận cũ.

`state.queue` là null hoặc có các trường `since` (epoch millis), `rating`, `mode` (CLASSIC/SPEED), `type` (luôn XEP_HANG). Client hiển thị phạm vi Elo tương ứng.

Server trả:

```json
{"type":"STATE","version":1,"serverTime":0,"data":{"user":{},"stats":{},"room":null,"queue":null,"game":null,"result":null}}
```

Các số minh họa trong envelope không dùng để giả lập trạng thái. `version` tăng theo sự kiện Server, Client bỏ STATE cũ. `game.question` chỉ có nội dung, bốn lựa chọn, mã trong trận, thứ tự, deadline và đáp án người chơi đã nộp. Classic `game.reveal` mới có đáp án/lời giải sau khi lượt đóng; Speed không có reveal trong trận.

- DAP_AN_DA_NHAN: xác nhận nhận đáp án; Speed kèm correct và points, Classic không lộ đúng/sai sớm.
- ERROR: message thân thiện, không làm Client tự cộng/trừ điểm.
- TOURNAMENT_UPDATED: id giải, Client tải lại dữ liệu.
- SESSION_REPLACED: tab khác đã tiếp quản, ngừng tự reconnect cho đến khi người dùng chọn Kết nối.

Không tự động gửi lại đáp án sau reconnect. Client yêu cầu/nhận STATE để biết đã nộp hay chưa; Server chống trùng dù Client bị sửa hoặc gửi trực tiếp socket.

Hủy/rời giải chỉ dành cho tài khoản USER đang hoạt động. Server khóa bản ghi giải trong giao dịch để kiểm tra quyền và trạng thái trước khi thay đổi. Chủ giải phải dùng cancel, không được leave. Người ngoài giải không được leave. Sau khi rời, đăng ký của người đó bị gỡ và không còn xuất hiện trong danh sách giải của họ; có thể tham gia lại nếu giải còn chờ và còn chỗ. Hủy xóa các đăng ký trước rồi xóa giải trong cùng giao dịch; chỉ cho phép giải đang chờ và chưa có nhánh đấu. Mã giải đã hủy không dùng lại được. Server giữ danh sách người nhận trước khi xóa để phát TOURNAMENT_UPDATED tới tất cả thành viên; người rời giải cũng được nhận cập nhật. Các thao tác không ảnh hưởng Elo. Client không hiển thị các giải HUY cũ.
