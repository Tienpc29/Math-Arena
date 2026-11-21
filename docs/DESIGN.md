# Thiết kế Math Arena

## Quyết định chính

- Một Spring Boot Server, nhiều trạng thái trận độc lập trong bộ nhớ. Sự kiện WS/reconnect/timeout được xếp FIFO có giới hạn; ghi thời điểm và enqueue nguyên tử. Timeout được đánh giá tại thời điểm enqueue, tránh xử lý vượt qua đáp án hợp lệ đã được nhận trước đó. Monitor chung bảo vệ thêm thao tác REST, ưu tiên tính đúng ở quy mô demo.
- REST xử lý quản lý; WebSocket xử lý sẵn sàng, bắt đầu, nộp đáp án, hàng đợi Ranked và thông báo trạng thái.
- MySQL là nguồn dữ liệu lâu dài, Flyway là nguồn schema. Không khôi phục trận giữa chừng sau restart.
- Tên Java theo quy ước tiếng Anh; annotation ánh xạ về bảng/thuộc tính tiếng Việt không dấu trong báo cáo.
- DTO công khai khác Entity: hash mật khẩu không xuất hiện trong API; câu hỏi đang chơi không có đáp án/lời giải. Admin có endpoint riêng được phân quyền.

## Quan hệ dữ liệu

```mermaid
erDiagram
  nguoi_dung ||--o{ thanh_vien_phong : tham_gia
  phong_choi ||--o{ thanh_vien_phong : chua
  phong_choi |o--o{ tran_dau : to_chuc
  nguoi_dung ||--o{ nguoi_choi_tran : thi_dau
  tran_dau ||--|{ nguoi_choi_tran : co_hai_nguoi
  tran_dau ||--|{ cau_hoi_tran : co_de
  cau_hoi ||--o{ cau_hoi_tran : sao_chep
  cau_hoi_tran ||--o{ luot_cau_hoi : phat_cho_nguoi
  nguoi_dung ||--o{ luot_cau_hoi : tra_loi
  tran_dau ||--o{ lich_su_xep_hang : cap_nhat
  nguoi_dung ||--o{ lich_su_xep_hang : co_lich_su
  giai_dau ||--o{ thanh_vien_giai_dau : dang_ky
  nguoi_dung ||--o{ thanh_vien_giai_dau : tham_du
  giai_dau ||--o{ cap_dau_giai : co_nhanh
  cap_dau_giai |o--o{ tran_dau : co_nhieu_lan_thi
```

| Bảng | Entity | Vai trò |
|---|---|---|
| nguoi_dung | User | Hồ sơ, BCrypt hash, vai trò, trạng thái, Rating |
| cau_hoi | Question | Ngân hàng đề và đáp án, số nguyên, độ khó, lời giải |
| phong_choi | Room | Mã phòng, chủ, chế độ và trạng thái |
| thanh_vien_phong | RoomMember | Thành viên hiện tại, sẵn sàng |
| tran_dau | Match | Mỗi lần thi đấu, cấu hình luật, liên kết cặp, lý do kết thúc |
| nguoi_choi_tran | Participant | Hai vị trí, điểm, số câu đúng, tổng thời lượng, kết quả/Elo |
| cau_hoi_tran | MatchQuestion | Bản sao bất biến của đề, thứ tự, câu chính/phụ |
| luot_cau_hoi | Attempt | Một câu/người, thời hạn, đáp án đầu tiên, điểm và cờ chấm |
| lich_su_xep_hang | RatingHistory | Hai thay đổi Elo sau Ranked hợp lệ |
| giai_dau | Tournament | Mã giải, số người, chủ giải, nhà vô địch |
| thanh_vien_giai_dau | TournamentMember | Thứ tự đăng ký và kết quả người tham gia |
| cap_dau_giai | Bracket | Vị trí nhánh, hai người, người thắng, trạng thái đấu lại |

Chi tiết kiểu dữ liệu/FK/CHECK/UQ chính xác nằm ở `source/server/src/main/resources/db/migration/V1__arena_schema.sql`. V2 thêm `nguoi_dung.phien_xac_thuc` để thu hồi JWT/vé khi đổi mật khẩu. PK tự tăng; các FK lịch sử dùng RESTRICT mặc định. Phòng được đóng thay vì xóa vật lý, câu hỏi được ẩn; không xóa lịch sử trận.

## Vai trò các lớp/hàm cần hiểu khi bảo vệ

- `MathArenaApplication`: khởi tạo Spring và scheduler.
- `BootstrapService.run`: đối soát trận gián đoạn, tạo ngân hàng 600 câu nếu rỗng, tạo Admin khi được cấu hình.
- `AccountService.register/login`: kiểm tra dữ liệu, BCrypt và cấp phiên JWT.
- `AccountService.rename/setAvatar/changePassword`: khóa dòng tài khoản khi sửa, không ghi đè mật khẩu/phiên mới bởi cập nhật hồ sơ chạy đồng thời. Đổi mật khẩu kiểm tra mật khẩu hiện tại, xác nhận và tăng authVersion.
- `AvatarService`: giới hạn kích thước, kiểm tra bằng ImageIO trước khi decode, cắt vuông và ghi PNG tên UUID vào thư mục local; URL ảnh được lưu trong hồ sơ.
- `PersistenceService.adminQuestions/adminUsers`: truy vấn/đếm cùng bộ lọc, phân trang offset theo ID, hỗ trợ size=0; không tải một tập bị cắt rồi lọc ở Client.
- `JwtService.issue/verify`: HS256, issuer, subject, expiry; so chữ ký constant-time. `JwtFilter` đọc tài khoản hiện tại để kiểm tra khóa/quyền.
- `ConnectionHub.issueTicket/consumeTicket`: vé ngẫu nhiên một lần, hạn 30 giây. `attach/owns/detach`: quyền điều khiển theo ID kết nối; callback đóng tab cũ không ngắt tab mới.
- `ArenaSocketHandler`: giới hạn 8 KB và 50 thông điệp/10 giây/kết nối; parse JSON, lấy thời điểm tiếp nhận rồi chuyển bộ điều phối.
- `ArenaService.command`: phân tuyến lệnh, kiểm tra danh tính/quyền kết nối. `start`: chiếm chỗ hai người. `tick`: xử lý deadline mà không ngủ thread.
- `openClassic/resolveClassic`: mốc chung, tính thưởng khi cả hai đã chốt, công bố kết quả 2,5 giây; dùng cùng logic cho câu phụ.
- `openSpeed/answer`: tiến độ riêng, đề chung, đáp án đúng mở ngay câu tiếp; sai có deadline phạt 3 giây.
- `checkDisconnect`: hạn riêng từng người; chờ người thứ hai khi cần phân biệt bỏ cuộc với VOID.
- `PersistenceService.createMatch`: lưu cấu hình và bản sao đề; `accept`: cập nhật có điều kiện; `score`: khóa lượt/cờ một lần và cộng tổng trong transaction; `finish`: khóa trận, chốt kết quả/Elo/nhánh cùng giao dịch.
- `recoverInterrupted`: chỉ cặp có trận bị gián đoạn mới chờ đấu lại; cặp chưa bắt đầu giữ CHO.
- `MathExpression`: parser số nguyên có kiểm tra ưu tiên, ngoặc, chia hết, chia 0, overflow; không thực thi code tùy ý.

## Trạng thái và thời gian

```mermaid
stateDiagram-v2
  [*] --> CHO
  CHO --> DANG_DAU
  DANG_DAU --> KET_THUC: Kết quả hợp lệ
  DANG_DAU --> HUY: Cả hai quá hạn reconnect
  DANG_DAU --> GIAN_DOAN: Restart hoặc lỗi hệ thống
```

Classic trong bộ nhớ: QUESTION → RESULT → QUESTION hoặc kết thúc/câu phụ. Speed: mỗi người có câu riêng và deadline phạt riêng; hạn trận 120 giây luôn được ưu tiên. Hết thời gian thì khóa đáp án, có thể chờ hết hạn reconnect để xác định kết quả cuối.

`ClockSource.nanoTime()` là cơ sở tính deadline/50 ms. `ClockSource.instant()` phục vụ UTC/epoch millis gửi Client và lịch sử. Client đếm ngược theo deadline, ping/pong ước lượng độ lệch; chỉ Server quyết định hợp lệ.

## Các giới hạn hiện tại

- Monitor điều phối chung và gửi trạng thái có truy vấn DB phù hợp demo, cần benchmark trước khi mở rộng; chưa tuyên bố khả năng chịu một lượng tải cụ thể.
- Một process backend; chưa có khôi phục trận đang chơi, Redis, cluster hoặc bù độ trễ từng đường truyền.
- JWT logout thông thường xóa phiên phía Client. Đổi mật khẩu tăng phiên xác thực trong DB để thu hồi JWT/vé cũ và đóng WS; khóa tài khoản/quyền cũng được kiểm tra phía Server.
- Admin cấu hình luật trực tiếp qua giao diện chưa có; luật chính thức cố định ở `Rules`, bản sao cấu hình được lưu trong mỗi trận.
- Ảnh đại diện lưu filesystem local, cần backup cùng database khi chuyển máy; chưa có object storage dùng chung giữa nhiều server.
- Danh sách quản trị phân trang offset, chưa dùng cursor. Các danh sách lịch sử/xếp hạng công khai vẫn có giới hạn riêng như README.
