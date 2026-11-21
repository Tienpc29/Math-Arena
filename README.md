# Math Arena — Đấu trường trí tuệ

Ứng dụng giải toán đối kháng trực tuyến của **Nhóm 09 — PTIT**, sử dụng React, Java 17, Spring Boot và MySQL. Client giao tiếp với server bằng REST API và WebSocket trên TCP. Server quyết định câu hỏi, thời hạn, đáp án, điểm và kết quả.

Giao diện dành cho máy tính, với chiều rộng nội dung tối thiểu 1024 px.

## Chạy nhanh trên Windows

Máy cần JDK 17, Maven 3.9.16 hoặc Maven Wrapper, Node.js 22.12+/24 và MySQL. Không cần Docker, Redis hoặc Postman.

1. Mở thư mục dự án trong VS Code.
2. Nếu chưa có `source/server/.env.local`, sao chép `source/server/.env.example` thành `.env.local`. Điền tài khoản MySQL thật. Giữ file này ở máy cá nhân; Git đã bỏ qua nó.
3. Mở **hai terminal PowerShell tại thư mục gốc dự án**.

Terminal backend:

```powershell
cd source/server
mvn.cmd spring-boot:run
```

Nếu máy chưa cài Maven, dùng `./mvnw.cmd spring-boot:run` thay lệnh cuối. Wrapper chính thức ghim Maven 3.9.16 và cần Internet cho lần tải đầu.

Terminal frontend:

```powershell
cd source/client
npm.cmd ci
npm.cmd run dev
```

Mở **http://localhost:5173** bằng Chrome/Edge. Backend ở **http://localhost:8080/api/health**. Cũng có thể mở `source/start-local.cmd` để chạy hai terminal riêng; giữ chúng mở và nhấn Ctrl+C khi muốn dừng.

`npm ci` chỉ cần chạy lần đầu hoặc khi `package-lock.json` thay đổi. Với npm mới có cơ chế chặn install scripts, nếu npm báo thiếu esbuild/native Tailwind thì chạy `npm.cmd approve-scripts esbuild @tailwindcss/oxide` rồi cài lại. Không cần nâng npm để chạy dự án.

### Cấu hình MySQL và JWT

```properties
DB_URL=jdbc:mysql://127.0.0.1:3306/math_arena?createDatabaseIfNotExist=true&serverTimezone=UTC&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=mat_khau_mysql_cua_ban
JWT_SECRET=chuoi_ngau_nhien_dai_it_nhat_32_ky_tu
ALLOWED_ORIGINS=http://localhost:5173,http://127.0.0.1:5173
```

`.env.local` được Spring đọc như file Java properties: không đặt dấu nháy quanh giá trị; ký tự `\` trong mật khẩu cần viết thành `\\`. Không gửi mật khẩu vào chat hay đưa lên GitHub. Tài khoản DB cần quyền tạo schema `math_arena` nếu chưa tồn tại, tạo bảng và đọc/ghi schema đó. Có thể tạo schema trước bằng Workbench, dùng một tài khoản riêng có quyền trên schema này.

Flyway chạy migration trong `source/server/src/main/resources/db/migration/`; Hibernate dùng `validate`, không tự ý sửa bảng. Có **12 bảng nghiệp vụ** và bảng kỹ thuật `flyway_schema_history`. Sau lần khởi tạo, không sửa migration đã áp dụng; tạo `V2__...sql` cho thay đổi mới.

Ngân hàng khởi tạo gồm 600 câu toán thật, được tạo một lần và lưu MySQL khi ngân hàng rỗng. Admin có thể bổ sung câu hỏi qua giao diện quản trị.

Nếu không cấu hình JWT_SECRET, server sinh khóa tạm cho phiên chạy hiện tại; restart sẽ yêu cầu đăng nhập lại. Hãy đặt khóa riêng để giữ phiên đăng nhập qua restart. Trận đang chơi vẫn được đánh dấu gián đoạn theo luật.

### Chơi hai người

1. Mở một cửa sổ thường và một cửa sổ ẩn danh, hoặc hai trình duyệt khác nhau.
2. Đăng ký hai tài khoản riêng. Mật khẩu tối thiểu 8 ký tự; tên đăng nhập dùng chữ thường, số, `_`.
3. Người A tạo phòng Classic. Người B nhập mã phòng ở trang đấu trường.
4. Cả hai nhấn **Tôi đã sẵn sàng**. Chủ phòng nhấn **Bắt đầu trận**.
5. Chơi đủ 10 câu; xem kết quả, lời giải và lịch sử. Khi trở về phòng, trạng thái sẵn sàng được đặt lại.
6. Rời phòng trước khi tìm Ranked hoặc bắt đầu giải đấu.

Token lưu trong `sessionStorage` theo tab; đăng xuất đóng WebSocket của tab hiện tại. Tab mới đăng nhập cùng tài khoản sẽ tiếp quản quyền điều khiển, tab cũ bị thu hồi. Không mở cùng một tài khoản ở hai tab để giả làm hai người chơi.

## Chức năng và luật đã hiện thực

| Chức năng | Hành vi |
|---|---|
| Tài khoản | Đăng ký, đăng nhập JWT, đăng xuất phía Client, sửa tên hiển thị, đổi mật khẩu, tải file ảnh đại diện; quyền USER/ADMIN |
| Phòng riêng | Sinh mã, tham gia tối đa hai người, sẵn sàng, chủ phòng bắt đầu, chuyển chủ khi chủ rời phòng chờ |
| Classic | 10 câu, 20 giây/câu, cùng câu và deadline; hiện kết quả 2,5 giây |
| Điểm Classic | Đúng +10; chỉ thưởng +5 khi cả hai đúng và chênh lệch **trên** 50 ms; ≤50 ms không thưởng |
| Speed | 120 giây; cùng bộ đề/thứ tự, tiến độ riêng; tối đa 15 giây/câu; đúng +10; sai −5 và nghỉ 3 giây |
| Ranked | Ghép tự động Đối kháng hoặc Đấu tốc độ, chung Elo 1000 ban đầu, K=24; phạm vi 100 → 400 theo thời gian chờ, hai bên đều phải đáp ứng phạm vi |
| Giải đấu | 4/8 người, xếp theo thứ tự đăng ký, tự chuyển nhánh; chủ giải phải đăng ký nếu muốn chơi |
| Câu phụ | Tối đa 5; xét đúng/sai, tốc độ >50 ms; sau đó số câu đúng, thời lượng đúng; vẫn hòa thì tạo trận mới với câu khác |
| Kết nối | Reconnect trước 15 giây riêng từng người; đồng hồ vẫn chạy; mất mạng quá hạn xử bỏ cuộc, cả hai quá hạn thì VOID |
| Restart | Trận chưa chốt thành INTERRUPTED; không thay đổi Elo, chỉ cặp giải bị ảnh hưởng chờ đấu lại |
| Lịch sử | Kết quả, điểm từng lượt, bản sao đề/đáp án/lời giải; người ngoài không được đọc chi tiết trận |
| Admin | Thống kê, khóa/mở tài khoản, thêm/sửa/ẩn câu hỏi; ID, tìm kiếm, bộ lọc và phân trang trên server; không tham gia thi đấu |

Speed không công bố đáp án/lời giải khi trận đang chạy. Server chỉ phát câu hiện tại của mỗi người. Nếu dùng hết danh sách đề đã nạp, server thêm câu vào cuối danh sách chung; không kết thúc sớm vì hết danh sách ban đầu. Các câu đã chọn không bị sửa khi Admin sửa ngân hàng.

Mọi trận ghép tự động đều tính Elo, gồm cả Đối kháng và Đấu tốc độ; bỏ cuộc hợp lệ vẫn cập nhật Elo. Phòng tự tạo/nhập mã, giải đấu, VOID và INTERRUPTED không đổi Elo. Hai chế độ dùng chung Elo; delta B đối dấu delta A, cập nhật cùng giao dịch. Các trận cũ giữ nguyên loại trận và điểm đã lưu.

### Tạo tài khoản quản trị

Không có tài khoản/mật khẩu Admin mặc định. Trong `.env.local`, điền:

```properties
ADMIN_USERNAME=ten_admin_rieng
ADMIN_PASSWORD=mat_khau_rieng_toi_thieu_12_ky_tu
```

Khởi động lại server. Tài khoản được tạo nếu tên đó chưa tồn tại. Đăng nhập bằng tài khoản vừa tạo để thấy mục **Quản trị**. Sau khi tạo có thể xóa ADMIN_PASSWORD khỏi file local. Cơ chế này không tự nâng quyền hoặc đặt lại mật khẩu một tài khoản đã tồn tại.

Admin có hai mục ở menu: **Bảng xếp hạng** và **Quản trị**. Mở hồ sơ từ ảnh/tên tài khoản ở đáy thanh điều hướng để xem thông tin, tải ảnh và đổi mật khẩu; nút đăng xuất nằm ngay bên cạnh. Admin không có chức năng chơi; backend cũng chặn các API/lệnh WebSocket thi đấu, và tài khoản Admin không nằm trong bảng xếp hạng người chơi.

### Hồ sơ, mật khẩu và ảnh tải lên

- Người chơi và Admin bấm ảnh/tên tài khoản ở đáy thanh điều hướng để mở hồ sơ. Nút mũi tên bên cạnh logo thu gọn thanh điều hướng; nút mở menu xuất hiện khi thanh điều hướng đã được thu gọn.
- Đổi mật khẩu yêu cầu mật khẩu hiện tại, mật khẩu mới tối thiểu 8 ký tự/tối đa 72 byte UTF-8 và xác nhận trùng khớp. Mật khẩu mới phải khác mật khẩu hiện tại. Khi đổi thành công, JWT/vé WebSocket cũ bị thu hồi theo phiên xác thực, kết nối cũ đóng và người dùng đăng nhập lại.
- Ảnh đại diện dùng file **PNG/JPEG ≤2 MB**, kích thước tối đa **4096 × 4096**. Server kiểm tra nội dung ảnh thật, cắt vuông giữa ảnh, lưu PNG 512 × 512 với tên ngẫu nhiên; không dùng tên file người dùng làm đường dẫn.
- File lưu ở `source/server/uploads/avatars/` khi chạy từ thư mục server. Có thể đổi bằng AVATAR_UPLOAD_DIR. Thư mục này được Git bỏ qua, cần giữ/backup cùng database nếu chuyển máy. Thay ảnh sẽ thay liên kết và dọn ảnh trước; đổi tên không xóa ảnh.
- Migration `V2__account_auth_version.sql` tự thêm phiên xác thực khi backend chạy, không xóa tài khoản hoặc lịch sử. Sau lần nâng cấp này cần đăng nhập lại một lần để nhận JWT có phiên xác thực.

### Quản lý câu hỏi và người dùng

- Danh sách câu hỏi có cột **ID** đầu tiên, tìm chính xác theo ID hoặc theo nội dung, lọc đồng thời **độ khó/trạng thái**.
- Danh sách người dùng có cột **ID**, tìm theo ID hoặc tên/tài khoản, lọc **vai trò/trạng thái**; không thể tự khóa tài khoản Admin đang dùng.
- Cả hai hỗ trợ **10 / 25 / 50 / 100 / Tất cả** dòng, trang đầu/trước/sau/cuối và tổng số kết quả. Lấy dữ liệu và đếm kết quả ở database; không còn cắt danh sách ở 100/200/600 bản ghi.
- API dùng page từ 0, size=0 để lấy tất cả bản ghi phù hợp. Khi trang hiện tại vượt số trang sau cập nhật, server trả trang cuối còn hợp lệ.

## Kiến trúc và mã nguồn

![Kiến trúc](statics/architecture.svg)

```text
React + Vite ── HTTP/JSON & WebSocket ── Spring Boot ── JPA/Flyway ── MySQL
```

```text
README.md                     Hướng dẫn đầy đủ và kết quả kiểm tra
INSTRUCTION.md                Nguyên bản repository giảng viên, không chỉnh sửa
statics/                      Sơ đồ và ảnh chụp chương trình thật
docs/                         Thiết kế, kế hoạch, giao thức và hướng dẫn bảo vệ
source/
  .gitignore
  start-local.cmd             Khởi động hai terminal trên Windows
  client/
    src/App.jsx               Giao diện tài khoản, phòng, thi đấu, giải, Admin
    src/components/           Hồ sơ, quản trị phân trang và UI dùng chung
    src/useArena.js            Kết nối WS, reconnect, tiếp quản tab, đồng bộ trạng thái
    src/api.js                fetch(), JWT header và lỗi HTTP
    src/styles.css            Tailwind cùng giao diện desktop
  server/
    pom.xml                   JDK 17, Spring Boot 3.5.11, Maven
    mvnw.cmd, mvnw, .mvn/     Maven Wrapper 3.9.16
    src/main/java/vn/ptit/matharena/
      controller/             REST API, request DTO và lỗi
      dto/                    Response DTO công khai; chặn lộ đáp án/hash mật khẩu
      security/               JWT HS256, filter, phân quyền
      websocket/              Vé một lần, kết nối điều khiển, giới hạn thông điệp
      game/                   Luật, đồng hồ và parser phép toán số nguyên
      entity/                 12 Entity ánh xạ bảng tiếng Việt không dấu
      repository/             Spring Data JPA
      service/                Điều phối, tài khoản, giao dịch, khởi tạo và recovery
    src/main/resources/db/migration/V1__arena_schema.sql
```

`ArenaService` giữ trạng thái từng trận trong bộ nhớ. WebSocket, reconnect và timeout đi qua hàng đợi FIFO có giới hạn 2048 sự kiện; thời điểm tiếp nhận và thao tác đưa vào hàng đợi được thực hiện cùng nhau. Callback timeout dùng thời điểm nó được đưa vào hàng đợi để không vượt qua đáp án hợp lệ đang chờ. Một khóa điều phối chung bảo vệ thêm các lệnh REST tạo phòng/trận trong **một server**. Không tạo một thread ngủ cho mỗi người/câu. Thiết kế ưu tiên tính đúng và khả năng giải thích của đồ án; chưa phải kiến trúc phân tán hoặc mô hình tối ưu cho tải lớn.

`PersistenceService` đặt ranh giới giao dịch. `accept()` chỉ đổi lượt DANG_MO một lần; `score()` dùng cờ chấm và khóa dữ liệu; `finish()` khóa trận, kiểm tra chưa chốt, cập nhật kết quả/Elo/nhánh trong giao dịch. Đáp án đúng chỉ được đưa vào DTO khi luật cho phép. `System.nanoTime()` đo thời lượng; UTC/epoch millis phục vụ lịch sử và đồng hồ Client.

ERD và giải thích chi tiết: [docs/DESIGN.md](docs/DESIGN.md). Giao thức: [docs/PROTOCOL.md](docs/PROTOCOL.md). Kế hoạch và phạm vi kiểm tra: [docs/IMPLEMENTATION.md](docs/IMPLEMENTATION.md).

Phân công nhóm Nhật, Tiến, Long, Đạt: [docs/PHAN_CONG_CONG_VIEC.md](docs/PHAN_CONG_CONG_VIEC.md), gồm trách nhiệm, phần phối hợp, kiểm thử và nội dung bảo vệ.

## Build

Backend, từ thư mục `source/server`:

```powershell
mvn.cmd package
```

Frontend, từ thư mục `source/client`:

```powershell
npm.cmd run build
```

JAR nằm trong `source/server/target/`; giao diện production nằm trong `source/client/dist/`.

## Chơi qua LAN giữa các máy tính

1. Hai máy cùng mạng; lấy IPv4 của máy chạy server bằng `ipconfig`.
2. Bổ sung `http://IP_MAY_CHU:5173` vào ALLOWED_ORIGINS trong `.env.local` rồi khởi động lại backend.
3. Nếu Windows hỏi, cho phép Java/Node trên mạng Private; chỉ mở cổng 5173 cho các máy demo cần truy cập.
4. Máy còn lại mở `http://IP_MAY_CHU:5173`. Vite proxy `/api` và `/ws` về backend local; không sửa URL trong source Client.
5. HTTP/WS dùng cho demo local/LAN tin cậy. Khi đưa ra Internet cần HTTPS/WSS, cấu hình origin cụ thể và quản lý khóa/DB phù hợp.

## Xử lý lỗi thường gặp

- **Access denied MySQL:** kiểm tra DB_USERNAME/DB_PASSWORD trong `.env.local`; thử cùng thông tin bằng Workbench. Không đổi user/password trong mã nguồn.
- **Cổng đã dùng:** dừng phiên server cũ bằng Ctrl+C; frontend dùng cổng cố định 5173. Đổi PORT backend thì cập nhật proxy Vite tương ứng.
- **Mất WebSocket:** kiểm tra backend, origin và tab khác. Không chạy hai backend dùng chung DB ở phiên bản này.
- **Token hết hạn sau restart:** đăng nhập lại; để khóa ổn định, đặt JWT_SECRET trong file local.
- **Không thấy Quản trị:** đăng nhập đúng tài khoản Admin được tạo từ cấu hình; tài khoản thường không tự có quyền này.
- **Flyway checksum mismatch:** giữ migration đã chạy nguyên bản; tạo migration mới. Không xóa schema để xử lý một cách tùy tiện.
- **Không đóng gói được JAR trên Windows:** nếu đang chạy `java -jar target/...jar`, hãy dừng phiên đó trước `mvn package` để nhả khóa file. Chạy bằng `mvn spring-boot:run` khi phát triển.
- **Mở Word thành ký tự lạ trong VS Code:** mở `.docx` bằng Microsoft Word; mã nguồn và README đọc trực tiếp trong VS Code.

## Thành viên và đóng góp

| Thành viên | Phạm vi theo phân công |
|---|---|
| Phan Công Tiến | Tài khoản, phòng đấu |
| Trần Hữu Nhật | Classic/Speed, kết quả |
| Ngô Thành Long | Matchmaking, Elo, lịch sử, xếp hạng |
| Bùi Tiến Đạt | Giải đấu, Admin, ngân hàng câu hỏi |

Nhóm 4 người đã được giảng viên chấp thuận theo thông tin nhóm cung cấp. INSTRUCTION.md được giữ nguyên kể cả quy định chung khác với ngoại lệ này. Mã hiện tại được hỗ trợ xây dựng bằng Codex; bảng trên là phân công, không phải xác nhận lịch sử commit cá nhân. Nhóm cần tự rà soát, hiểu mã, kiểm thử, phát triển và ghi nhận đóng góp thật khi làm việc trên GitHub.

Repository lấy cấu trúc và lịch sử gốc từ [jnp-project-starter](https://github.com/hungdn1701/jnp-project-starter); remote `upstream` trỏ đến repo mẫu, chưa push hoặc tạo repository GitHub của nhóm.

## Tài liệu tham khảo

- [Spring Boot 3.5 — yêu cầu hệ thống](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [React](https://react.dev/), [Vite](https://vite.dev/guide/), [Tailwind CSS](https://tailwindcss.com/)
- [Spring WebSocket](https://docs.spring.io/spring-framework/reference/web/websocket.html)
- [WebSocket RFC 6455](https://www.rfc-editor.org/rfc/rfc6455)
- [Java System.nanoTime](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/System.html#nanoTime())
- [MySQL](https://dev.mysql.com/doc/), [Flyway](https://documentation.red-gate.com/fd)
- Kỹ năng [Sites](C:/Users/Admin/.codex/plugins/cache/openai-curated-remote/sites/1.1.5/skills/sites/SKILL.md) được áp dụng cho phần xây dựng/kiểm tra giao diện local.
