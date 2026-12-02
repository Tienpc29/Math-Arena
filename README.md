# BÀI TẬP LỚN: LẬP TRÌNH MẠNG

## Math Arena — Hệ thống thi đấu giải toán trực tuyến

> Ứng dụng web thi đấu giải toán đối kháng trực tuyến theo thời gian thực của **Nhóm 08 — Khoa CNTT 1 (PTIT)**, xây dựng theo kiến trúc **Client–Server (Server-Authoritative)** sử dụng **React 19 + Vite**, **Java 17 + Spring Boot 3.5.11**, **MySQL (InnoDB)** và giao tiếp qua **REST API (HTTP/JSON)** kết hợp **WebSocket trên nền TCP**.

---

## 🧑‍💻 THÔNG TIN NHÓM

- **Tên nhóm:** Nhóm 08 – Lập trình mạng
- **Chủ đề đã đăng ký:** Xây dựng hệ thống thi đấu giải toán trực tuyến (**Math Arena**)
- **Giảng viên hướng dẫn:** ThS. Nguyễn Quốc Huy
- **Repository:** https://github.com/Tienpc29/Math-Arena.git

### Bảng phân công tổng thể

| STT | Họ và Tên | MSSV | Đóng góp chính |
|-----|-----------|------|----------------|
| 1 | Bùi Tiến Đạt | B23DCCN124 | **1. Quản lý tài khoản & Hồ sơ; 2. Tạo và tham gia phòng riêng** |
| 2 | Trần Hữu Nhật | B23DCCN627 | **3. Thi đấu Classic & Speed; 4. Chấm điểm và kết quả trận** |
| 3 | Phan Công Tiến | B23DCCN823 | **5. Ghép trận Ranked & Elo; 6. Bảng xếp hạng, lịch sử & Kết nối WebSocket** |
| 4 | Ngô Thành Long | B23DCCN501 | **7. Giải đấu 4/8 người; 8. Quản trị Admin & Ngân hàng đề** |

### Phân công công việc chi tiết từng thành viên

#### 1. Bùi Tiến Đạt (`B23DCCN124`) — Tài khoản, Hồ sơ & Phòng đấu riêng
- **Quản lý tài khoản & bảo mật:**
  - Đăng ký (`username`, `email`, `password`, `displayName`), kiểm tra trùng lặp, băm mật khẩu bằng **BCrypt**.
  - Đăng nhập cấp **JWT HS256** (thời hạn 2 giờ), bộ lọc `JwtFilter` xác thực chữ ký theo thời gian hằng và đối chiếu `phien_xac_thuc` (`authVersion`).
  - Phân quyền `USER` / `ADMIN` trong `SecurityConfig` (chặn `ADMIN` tham gia thi đấu và chặn `USER` truy cập `/api/admin/**`); giới hạn tần suất đăng nhập/đăng ký (`30 req/phút/IP`).
- **Hồ sơ & ảnh đại diện:**
  - Hồ sơ hiển thị tên hiển thị, tên đăng nhập, email (chỉ trả email cho chính chủ tài khoản); đổi mật khẩu tăng `phien_xac_thuc` để thu hồi toàn bộ JWT/vé WebSocket cũ.
  - Tải ảnh đại diện PNG/JPEG (`<= 2 MB`, `<= 4096 × 4096 px`), kiểm tra định dạng thực bằng `ImageIO`, cắt vuông chuẩn hóa PNG `512 × 512` và lưu bằng tên UUID (`AvatarService`).
- **Phòng đấu riêng:**
  - Tạo phòng `CLASSIC` / `SPEED` sinh mã 8 ký tự, nhập mã tham gia (tối đa 2 người), gửi trạng thái sẵn sàng (`SAN_SANG`), chỉ chủ phòng được bắt đầu trận (`BAT_DAU_TRAN`), rời phòng chờ tự chuyển chủ phòng hoặc đóng phòng nếu trống.
- **Mã nguồn & bảng dữ liệu phụ trách:** `AccountService`, `AvatarService`, `JwtService`, `JwtFilter`, `SecurityConfig`, `PlayerPrincipal`, `UserRepository`, `ProfilePanel.jsx`, phần `Auth`/`RoomFinder`/`Room` trong `App.jsx`; bảng `nguoi_dung`, `phong_choi`, `thanh_vien_phong`.

#### 2. Trần Hữu Nhật (`B23DCCN627`) — Thi đấu Classic & Speed, Chấm điểm & Kết quả
- **Điều phối trận đấu thời gian thực (`ArenaService`):**
  - Xử lý tuần tự sự kiện qua hàng đợi FIFO (`ArrayBlockingQueue(2048)`) trên luồng đơn `arena-events`, đóng dấu thời điểm tiếp nhận `clock.nanoTime()` nguyên tử qua `arrivalLock` và bộ định thời tập trung `@Scheduled(fixedDelay = 100)`.
  - Chế độ **Classic (Đối kháng):** 10 câu chính, `20s`/câu, đồng bộ đề và deadline cho 2 người, công bố đáp án/lời giải `2,5s` sau mỗi lượt; đúng `+10`, thưởng `+5` chỉ khi cả hai cùng đúng và chênh lệch `> 50 ms`.
  - Chế độ **Speed (Đấu tốc độ):** `120s` toàn trận, tối đa `15s`/câu, tiến độ độc lập trên cùng bộ đề; đúng `+10` chuyển câu ngay, sai `-5` và nghỉ phạt `3s`; tự động bổ sung câu mới nếu hết bộ đề nạp ban đầu.
- **Tính đúng đắn, câu phụ & xử lý sự cố mạng:**
  - Chống nộp trùng đáp án bằng cập nhật SQL có điều kiện (`WHERE status = 'DANG_MO'`), chấm một lần bằng khóa `PESSIMISTIC_WRITE` và cờ `da_cham_diem`.
  - Chụp bản sao bất biến đề thi (`cau_hoi_tran`) và cấu hình luật (`cau_hinh_luat`) khi khởi tạo trận để sửa ngân hàng đề không làm đổi lịch sử trận cũ.
  - Triển khai tối đa **5 câu phụ** (`PHU`) cho trận giải đấu khi hòa sau 10 câu chính; theo dõi 2 deadline mất kết nối `15s` độc lập để phân biệt bỏ cuộc (`BO_CUOC`) với hủy trận khi cả hai quá hạn (`HUY`); phục hồi trận đang mở thành `GIAN_DOAN` khi server khởi động lại (`recoverInterrupted`).
- **Mã nguồn & bảng dữ liệu phụ trách:** `Rules`, `ClockSource`, phần runtime/game trong `ArenaService` và `PersistenceService`, giao diện `Battle`/`Result`/`ModeHelp` trong `App.jsx`; bảng `tran_dau`, `nguoi_choi_tran`, `cau_hoi_tran`, `luot_cau_hoi`.

#### 3. Phan Công Tiến (`B23DCCN823`) — Ghép trận Ranked, Elo, BXH, Lịch sử & Kết nối WebSocket
- **Kết nối WebSocket & đồng bộ phiên Client–Server:**
  - Cơ chế bắt tay bảo mật hai bước: xin **vé dùng một lần (One-Time WS Ticket)** hạn 30 giây qua `POST /api/auth/ws-ticket`, kiểm tra `ALLOWED_ORIGINS` và tiêu thụ vé tại `WebSocketConfig` (không đưa JWT lên URL).
  - Kiểm soát một phiên điều khiển duy nhất trên mỗi tài khoản (`ConnectionHub`): tab mới tiếp quản tài khoản sẽ gửi `SESSION_REPLACED` và đóng tab cũ mã `4001`, dùng `sessionId` khi `detach` để callback tab cũ không ngắt nhầm tab mới; giới hạn 8 KB/bản tin và `50 tin/10 giây/session` tại `ArenaSocketHandler`.
  - Hook `useArena.js` phía Client: tự động xin vé, heartbeat `PING`/`PONG` mỗi 10 giây, ước lượng độ lệch đồng hồ `offset`, loại bỏ gói `STATE` cũ bằng `version`, và tự động reconnect (`600 ms` → `2000 ms`).
- **Ghép trận Ranked & cập nhật Elo:**
  - Hai hàng đợi Ranked tách theo chế độ `CLASSIC` và `SPEED` (`TIM_TRAN_NGAU_NHIEN`, `HUY_TIM_TRAN`), dọn người ngắt kết nối khỏi hàng đợi.
  - Mở rộng phạm vi tìm kiếm Elo từ `±100`, tăng `±50` mỗi `10s` chờ tới tối đa `±400`, ghép khi thỏa đồng thời phạm vi của cả hai người chơi.
  - Công thức **Elo K = 24** (`Rules.eloDelta`) dùng chung cho cả Đối kháng và Đấu tốc độ (`V3__ranked_speed_matches`); khóa tài khoản theo thứ tự ID tăng dần, cập nhật Elo và ghi 2 dòng `lich_su_xep_hang` đúng 1 lần trong cùng giao dịch chốt trận `KET_THUC`.
- **Bảng xếp hạng & lịch sử trận:**
  - `GET /api/rankings` trả Top 50 người chơi `USER` đang hoạt động (loại trừ `ADMIN`) kèm danh hiệu; `GET /api/matches` và `GET /api/matches/{id}` trả 50 trận gần nhất và chi tiết từng câu hỏi/lời giải theo quyền người tham gia.
- **Mã nguồn & bảng dữ liệu phụ trách:** `useArena.js`, `WebSocketConfig`, `ArenaSocketHandler`, `ConnectionHub`, `V3__ranked_speed_matches`, phần Ranked/Elo/BXH/lịch sử trong `ArenaService`, `PersistenceService`, `Rules`, `QueueModal`/`ArenaLobby`/`Rankings`/`MatchHistory` trong `App.jsx`; bảng `lich_su_xep_hang`, `nguoi_dung.diem_xep_hang`.

#### 4. Ngô Thành Long (`B23DCCN501`) — Giải đấu 4/8 người, Quản trị Admin & Ngân hàng đề
- **Giải đấu loại trực tiếp (4 hoặc 8 người):**
  - Tạo giải (`capacity = 4` hoặc `8`), tham gia bằng mã, rời giải hoặc chủ giải hủy giải khi đang `CHO`.
  - Chia nhánh theo thứ tự đăng ký (4 người: Bán kết → Chung kết; 8 người: Tứ kết → Bán kết → Chung kết), tự động khởi tạo cặp đấu khi cả hai người trực tuyến và không bận, đẩy người thắng lên vòng kế tiếp, xử lý đấu lại (`CHO_DAU_LAI`) với bộ câu hỏi mới và ghi nhận nhà vô địch (`ma_vo_dich`).
- **Quản trị hệ thống & Ngân hàng câu hỏi:**
  - Trang quản trị (`AdminPanel`): thống kê tổng quan 4 chỉ số (`GET /api/admin/stats`: tài khoản, câu hỏi, trận đấu, giải đấu).
  - Quản lý người dùng & câu hỏi với tìm kiếm theo ID/từ khóa, lọc đa điều kiện, phân trang phía server (`10 / 25 / 50 / 100 / Tất cả`), khóa/mở khóa tài khoản (chặn tự khóa chính mình và đóng ngay WebSocket tài khoản bị khóa), thêm/sửa/ẩn mềm (`TAM_AN`) câu hỏi.
  - Trình phân tích biểu thức số nguyên `MathExpression` (recursive-descent parser kiểm tra toán tử `+ − × ÷`, ngoặc `()`, chia hết, chia 0, tràn số và đối chiếu khớp đáp án đúng); khởi tạo ngân hàng 600 câu hỏi mẫu trong `BootstrapService` và tổng hợp ERD/Flyway migration.
- **Mã nguồn & bảng dữ liệu phụ trách:** `TournamentsPanel.jsx`, `AdminPanel.jsx`, `MathExpression`, `QuestionRepository`, `BootstrapService`, Flyway `V1`/`V2`, phần giải đấu & quản trị trong `PersistenceService`; bảng `giai_dau`, `thanh_vien_giai_dau`, `cap_dau_giai`, `cau_hoi`.

---

## 🧠 MÔ TẢ HỆ THỐNG

**Math Arena** là ứng dụng thi đấu giải toán trực tuyến 1v1 theo thời gian thực. Toàn bộ đề thi, thời hạn trả lời, điểm số, hệ số xếp hạng Elo và nhánh giải đấu đều do Server quyết định (**Server-Authoritative**); Client chỉ hiển thị trạng thái và gửi thao tác người dùng.

- **Giao diện hỗ trợ máy tính:** Chiều rộng nội dung tối thiểu `1024 px`.
- **Ba hình thức thi đấu:**
  1. **Đấu xếp hạng (Ranked):** Ghép cặp tự động theo Elo (`CLASSIC` và `SPEED`), tính điểm Elo (`K = 24`, khởi tạo `1000`).
  2. **Chơi với bạn bè (Phòng riêng):** Tạo mã mời 8 ký tự, sẵn sàng 2 người, chơi giao hữu (`THUONG`, không đổi Elo).
  3. **Giải đấu loại trực tiếp (Tournament):** Quy mô `4` hoặc `8` người thi đấu `CLASSIC`, có tối đa 5 câu phụ phân định hòa và cơ chế đấu lại nếu vẫn bằng mọi chỉ số phụ.

**Cấu trúc logic tổng quát:**
```text
React 19 + Vite (:5173)  ── HTTP/JSON (REST) & WebSocket/TCP (:8080) ──  Spring Boot 3.5  ── JPA / Flyway ──  MySQL (12 bảng)
```

**Sơ đồ kiến trúc hệ thống:**

![System Architecture](./statics/architecture.svg)

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ / Thư viện | Phiên bản | Ghi chú |
|---|---|---|---|
| **Server** | Java JDK & Spring Boot | Java 17, Spring Boot 3.5.11 | Web, WebSocket, Spring Security, Data JPA, Validation |
| **Client** | React, Vite, Tailwind CSS, Lucide React | React 19.1.0, Vite 6.3.5, Tailwind 4.1.11 | Giao diện SPA, Vite proxy `/api` và `/ws` về `:8080` |
| **Database** | MySQL (InnoDB) & Flyway | MySQL 8.x, Flyway Core/MySQL | 12 bảng nghiệp vụ (`V1`, `V2`, `V3`) + `flyway_schema_history`; Hibernate `validate` |
| **Bảo mật & Giao thức** | BCrypt, JWT HS256, WebSocket RFC 6455 | Tự cài đặt `JwtService` & `ConnectionHub` | Vé WS 1 lần 30s, kiểm tra `authVersion`, `ALLOWED_ORIGINS`, Rate limit |
| **Build Tool** | Maven Wrapper & npm | Maven 3.9.16, Node.js 22.12+/24 | Đóng gói `target/*.jar` và `client/dist/` |

---

## 🚀 HƯỚNG DẪN CHẠY DỰ ÁN

### 1. Clone repository
```powershell
git clone https://github.com/Tienpc29/Math-Arena.git
cd "Math-Arena"
```

### 2. Cấu hình môi trường (`source/server/.env.local`)
Sao chép `source/server/.env.example` thành `source/server/.env.local` và điền thông tin MySQL thật (File này đã được `.gitignore` loại trừ khỏi Git):

```properties
DB_URL=jdbc:mysql://127.0.0.1:3306/math_arena?createDatabaseIfNotExist=true&serverTimezone=UTC&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=mat_khau_mysql_cua_ban
JWT_SECRET=chuoi_ngau_nhien_dai_it_nhat_32_ky_tu
ALLOWED_ORIGINS=http://localhost:5173,http://127.0.0.1:5173
# Tùy chọn tạo tài khoản Admin lần đầu (tối thiểu 12 ký tự mật khẩu):
# ADMIN_USERNAME=admin
# ADMIN_PASSWORD=mat_khau_admin_toi_thieu_12_ky_tu
```

### 3. Chạy server (Terminal 1)
```powershell
cd source/server
mvn.cmd spring-boot:run
```
*(Nếu chưa cài sẵn Maven trên máy, dùng `./mvnw.cmd spring-boot:run`. Backend chạy ở `http://localhost:8080`, tự chạy Flyway migration và sinh 600 câu hỏi toán học mẫu khi bảng `cau_hoi` còn trống).*

### 4. Chạy client (Terminal 2)
```powershell
cd source/client
npm.cmd ci
npm.cmd run dev
```
*(Có thể chạy nhanh cả 2 bằng `source/start-local.cmd` trên Windows. Sau khi chạy, mở trình duyệt tại **http://localhost:5173**).*

### 5. Đóng gói Production & Chơi qua LAN
- **Build Backend:** `cd source/server && mvn.cmd package` (tạo JAR trong `source/server/target/`).
- **Build Frontend:** `cd source/client && npm.cmd run build` (tạo bundle tĩnh trong `source/client/dist/`).
- **Chơi qua mạng LAN:** Lấy IPv4 máy chủ (`ipconfig`), bổ sung `http://<IP_MAY_CHU>:5173` vào `ALLOWED_ORIGINS` trong `.env.local`, khởi động lại server; máy khác trong cùng mạng mở `http://<IP_MAY_CHU>:5173`.

### 6. Kiểm thử nhanh
```powershell
# Kiểm tra health endpoint của Backend
curl http://localhost:8080/api/health
```
- Mở một cửa sổ trình duyệt thường và một cửa sổ ẩn danh tại `http://localhost:5173` (token lưu riêng theo tab trong `sessionStorage`), đăng ký 2 tài khoản `USER` để thử nghiệm Phòng riêng, Đấu xếp hạng Ranked hoặc Giải đấu 4 người.

---

## 🔗 GIAO TIẾP (GIAO THỨC SỬ DỤNG)

### 1. REST API (`/api`)
Ngoại trừ `/api/health`, `/api/auth/register`, `/api/auth/login` và `/api/avatars/{filename}`, mọi request cần header `Authorization: Bearer <JWT>`. Lỗi trả JSON `{"message": "..."}` với các mã `400`, `401`, `403`, `404`, `409`, `413`, `429`.

| Nhóm | Method & Endpoint | Quyền | Nội dung |
|---|---|---|---|
| **Hệ thống** | `GET /api/health` | Công khai | Kiểm tra trạng thái server (`{"status":"ok","application":"Math Arena"}`) |
| **Xác thực** | `POST /api/auth/register` | Công khai | Đăng ký (`username, email, password, displayName`) → `{token, user}` |
| | `POST /api/auth/login` | Công khai | Đăng nhập (`username, password`) → `{token, user}` |
| | `POST /api/auth/ws-ticket` | Đã đăng nhập | Cấp vé kết nối WebSocket dùng 1 lần, hạn 30 giây |
| **Hồ sơ & Trạng thái** | `GET, PUT /api/me` | Đã đăng nhập | Lấy hồ sơ/thống kê cá nhân; `PUT` cập nhật `displayName` |
| | `POST /api/me/password` | Đã đăng nhập | Đổi mật khẩu, tăng `authVersion`, thu hồi JWT/vé cũ và đóng WS |
| | `POST /api/me/avatar` | Đã đăng nhập | Upload `multipart/form-data` (`file`), chuẩn hóa PNG `512 × 512` |
| | `GET /api/avatars/{filename}` | Công khai | Lấy file ảnh đại diện PNG |
| | `GET /api/state` | Đã đăng nhập | Bản chụp toàn bộ trạng thái (`user, stats, room, queue, game, result`) |
| **Phòng riêng** | `POST /api/rooms` | `USER` | Tạo phòng chờ (`mode`: `CLASSIC` \| `SPEED`) |
| | `POST /api/rooms/join` | `USER` | Vào phòng bằng `code` |
| | `POST /api/rooms/leave` | `USER` | Rời phòng chờ |
| **BXH & Lịch sử** | `GET /api/rankings` | Đã đăng nhập | Top 50 tài khoản `USER` hoạt động theo Elo |
| | `GET /api/matches` | `USER` | 50 trận đấu gần nhất của bản thân |
| | `GET /api/matches/{id}` | `USER` | Chi tiết câu hỏi/đáp án/lời giải (chỉ người tham gia trận) |
| **Giải đấu** | `GET, POST /api/tournaments` | `USER` | Danh sách giải đã tham gia; tạo giải (`name, capacity`: `4` \| `8`) |
| | `POST /api/tournaments/join` | `USER` | Tham gia giải bằng `code` |
| | `GET /api/tournaments/{id}` | `USER` | Chi tiết thành viên, nhánh đấu và nhà vô địch |
| | `POST /api/tournaments/{id}/start` | `USER` (Chủ giải) | Bắt đầu giải khi đủ người, trực tuyến và không bận |
| | `POST /api/tournaments/{id}/cancel` | `USER` (Chủ giải) | Hủy giải đang `CHO` và xóa toàn bộ đăng ký |
| | `POST /api/tournaments/{id}/leave` | `USER` | Thành viên (không phải chủ giải) rời giải đang `CHO` |
| **Quản trị** | `GET /api/admin/stats` | `ADMIN` | Thống kê 4 chỉ số (`users, questions, matches, tournaments`) |
| | `GET /api/admin/users` | `ADMIN` | Phân trang (`page, size, id, role, status, search`) |
| | `PUT /api/admin/users/{id}/status` | `ADMIN` | Khóa/mở khóa (`HOAT_DONG` \| `KHOA`) |
| | `GET, POST /api/admin/questions` | `ADMIN` | Phân trang (`page, size, id, difficulty, status, search`); thêm câu hỏi |
| | `PUT, DELETE /api/admin/questions/{id}` | `ADMIN` | Sửa / ẩn mềm (`TAM_AN`) câu hỏi |

### 2. WebSocket (`/ws?ticket=<vé>`)
1. Client gọi `POST /api/auth/ws-ticket` để lấy vé 30s rồi kết nối `ws://localhost:5173/ws?ticket=<vé>`.
2. **Client → Server:** `PING` (`clientTime`), `GET_STATE`, `SAN_SANG` (`ready`), `BAT_DAU_TRAN`, `GUI_DAP_AN` (`matchId, matchQuestionId, optionId`), `TIM_TRAN` / `TIM_TRAN_NGAU_NHIEN` (`mode`), `HUY_TIM_TRAN`, `BO_CUOC`, `CLEAR_RESULT`.
3. **Server → Client:** `STATE` (`version, serverTime, data`), `PONG`, `DAP_AN_DA_NHAN` (Classic: `matchId, matchQuestionId`; Speed: `matchId, correct, points`), `TOURNAMENT_UPDATED` (`id`), `SESSION_REPLACED` (kèm close `4001`), `ERROR`.

---

## 📊 KẾT QUẢ THỰC NGHIỆM

Hệ thống đã triển khai và kiểm thử hoạt động đầy đủ trên môi trường local và mạng LAN với các kịch bản chính:
- **Đăng ký, đăng nhập & bảo mật phiên:** Xác thực JWT HS256, upload ảnh đại diện chuẩn hóa PNG `512 × 512`, đổi mật khẩu thu hồi ngay phiên cũ.
- **Thi đấu Classic & Speed:** Đồng bộ thời gian real-time qua `PING`/`PONG` (`offset`), tính thưởng `+5` ở chênh lệch `> 50 ms`, phạt `-5` và chờ `3s` ở Speed, chống nộp/chấm trùng.
- **Ghép trận Ranked & Elo:** Mở rộng phạm vi `±100 → ±400`, cập nhật Elo `K = 24` đúng 1 lần trong transaction và ghi lịch sử `lich_su_xep_hang`.
- **Giải đấu 4/8 người & Quản trị:** Tự động chia nhánh, đấu câu phụ/đấu lại, thống kê Admin và phân trang/lọc server cho 600+ câu hỏi và tài khoản.
- **Chịu lỗi mạng:** Tự reconnect trong 15s, phân biệt `BO_CUOC` với `HUY` khi cả hai mất mạng, kiểm soát đơn tab `SESSION_REPLACED` và đánh dấu `GIAN_DOAN` khi server restart.

---

## 🧩 CẤU TRÚC DỰ ÁN

```text
Math Arena/
├── README.md                              # Tài liệu tổng quan, phân công và hướng dẫn chạy
├── INSTRUCTION.md                         # Tài liệu hướng dẫn gốc của giảng viên (không chỉnh sửa)
├── statics/                               # Tài nguyên tĩnh và sơ đồ kiến trúc
│   ├── architecture.svg
│   ├── diagram.png
│   └── logo.png
└── source/
    ├── .gitignore
    ├── start-local.cmd                    # Script khởi động 2 terminal trên Windows
    ├── run-server.cmd / run-client.cmd
    ├── client/                            # Module Frontend (React 19 + Vite 6.3.5 + Tailwind 4)
    │   ├── package.json
    │   ├── vite.config.js                 # Proxy /api và /ws về :8080
    │   ├── index.html
    │   └── src/
    │       ├── main.jsx
    │       ├── api.js                     # fetch() HTTP/JSON kèm JWT
    │       ├── useArena.js                # WebSocket, ws-ticket, PING/PONG, reconnect
    │       ├── App.jsx                    # Giao diện Auth, Home, Arena, Room, Battle, Result, Rankings
    │       └── components/                # Common.jsx, ProfilePanel.jsx, TournamentsPanel.jsx, AdminPanel.jsx
    └── server/                            # Module Backend (Java 17 + Spring Boot 3.5.11)
        ├── pom.xml
        ├── mvnw / mvnw.cmd / .mvn/        # Maven Wrapper 3.9.16
        ├── README.md
        ├── .env.example
        └── src/main/
            ├── resources/
            │   ├── application.properties
            │   └── db/migration/
            │       ├── V1__arena_schema.sql
            │       └── V2__account_auth_version.sql
            └── java/
                ├── db/migration/
                │   └── V3__ranked_speed_matches.java
                └── vn/ptit/matharena/
                    ├── MathArenaApplication.java
                    ├── controller/        # ApiController, ApiErrorHandler
                    ├── dto/               # ApiException, Views
                    ├── entity/            # 12 JPA Entities ánh xạ bảng MySQL
                    ├── game/              # ClockSource, MathExpression, Rules
                    ├── repository/        # UserRepository, QuestionRepository
                    ├── security/          # SecurityConfig, JwtService, JwtFilter, PlayerPrincipal
                    ├── service/           # AccountService, AvatarService, ArenaService, PersistenceService, BootstrapService
                    └── websocket/         # WebSocketConfig, ArenaSocketHandler, ConnectionHub
```

---

## 🧩 HƯỚNG PHÁT TRIỂN THÊM

- [ ] Tích hợp Redis lưu snapshot trạng thái trận/hàng đợi Ranked để hỗ trợ nhiều server (Clustering) và khôi phục trận đang đấu sau khi restart.
- [ ] Cấu hình HTTPS/WSS với Reverse Proxy (Nginx) và lưu ảnh đại diện trên Object Storage (S3/MinIO) khi triển khai Internet.
- [ ] Bổ sung chế độ luyện tập đơn / đấu với Bot AI và cho phép Admin cấu hình luật thi đấu trực tiếp trên giao diện quản trị.
- [ ] Tối ưu giao diện Responsive cho thiết bị di động và bổ sung dạng toán nâng cao hiển thị công thức LaTeX.

---

## 📝 GHI CHÚ

- Repository tuân thủ đúng cấu trúc trong `INSTRUCTION.md` (giữ nguyên file `INSTRUCTION.md`).
- Không đưa `.env.local`, mật khẩu MySQL, `JWT_SECRET` hay thư mục `uploads/` lên Git.
- Nhóm 4 thành viên đã được thống nhất theo cấu trúc báo cáo của Nhóm 08; phân công chi tiết được cập nhật đồng bộ với báo cáo thực tế.

---

## 📚 TÀI LIỆU THAM KHẢO

- [Spring Boot 3.5 — System Requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Spring Framework — WebSocket Support](https://docs.spring.io/spring-framework/reference/web/websocket.html)
- [IETF RFC 6455 — The WebSocket Protocol](https://www.rfc-editor.org/rfc/rfc6455)
- [React](https://react.dev/), [Vite](https://vite.dev/guide/), [Tailwind CSS](https://tailwindcss.com/)
- [MySQL 8.0 Reference Manual](https://dev.mysql.com/doc/), [Flyway Documentation](https://documentation.red-gate.com/fd)
