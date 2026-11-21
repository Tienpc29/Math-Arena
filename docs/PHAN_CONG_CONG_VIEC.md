# PHÂN CÔNG CÔNG VIỆC DỰ ÁN MATH ARENA

**Nhóm:** Nhật, Tiến, Long, Đạt.  
**Phạm vi:** triển khai, rà soát, kiểm thử, tích hợp và trình bày đồ án game lập trình mạng Math Arena.  
**Công nghệ hiện tại:** React/Vite, Java 17, Spring Boot, Maven 3.9.16, MySQL, REST API và WebSocket trên TCP.

## 1. Nguyên tắc phân công

- Mỗi chức năng có một người chịu trách nhiệm chính, bao gồm giao diện, backend, dữ liệu, kiểm thử và tài liệu của chức năng đó.
- Dùng chung luật và cấu trúc thông điệp. Server quyết định thời gian, điểm và kết quả; client hiển thị và gửi thao tác.
- Phần mã dùng chung được sửa theo phạm vi đã thống nhất, có người tích hợp và người kiểm tra chéo.
- Bản phân công này xác định trách nhiệm tiếp theo trên mã nguồn hiện có; tiến độ và đóng góp được ghi theo công việc thực tế của từng người.
- Tên cột sử dụng trong báo cáo: **Phạm vi triển khai, kiểm thử và hoàn thiện**.

## 2. Bảng phân công tổng thể

| Thành viên | Chức năng phụ trách | Phạm vi triển khai, kiểm thử và hoàn thiện |
|---|---|---|
| Nhật | 1. Quản lý tài khoản | Đăng ký, đăng nhập, đăng xuất phía client, JWT, kiểm tra phiên, hồ sơ, đổi mật khẩu, tải ảnh, quyền USER/ADMIN và bảo vệ API. |
| Nhật | 2. Tạo và tham gia phòng | Tạo mã phòng, chọn Classic/Speed, nhập mã, giới hạn hai người, sẵn sàng, chủ phòng, rời phòng và chuyển chủ khi cần. |
| Tiến | 3. Thi đấu Classic và Speed | Giao diện chơi, vòng đời trận, phát câu hỏi, nhận đáp án, deadline, đồng bộ thời gian, tiến độ Speed và điều phối sự kiện WebSocket. |
| Tiến | 4. Chấm điểm và kết quả | Luật điểm, thưởng nhanh, phạt Speed, chống nộp/chấm trùng, bỏ cuộc, kết quả, bản sao đề, lưu trận, câu phụ và xử lý gián đoạn. |
| Long | 5. Ghép trận theo trình độ | Hàng đợi Ranked, tìm/hủy tìm, mở rộng phạm vi Rating, ghép đủ điều kiện và bàn giao hai người cho bộ xử lý Classic. |
| Long | 6. Bảng xếp hạng và lịch sử | Công thức Elo, cập nhật một lần cùng giao dịch chốt trận, lịch sử Elo, xếp hạng, thống kê, lịch sử và chi tiết trận theo quyền. |
| Đạt | 7. Giải đấu 4/8 người | Tạo/tham gia giải, danh sách giải đã đăng ký, chia nhánh, điều kiện bắt đầu, tạo cặp, chuyển vòng, đấu lại và xác định vô địch. |
| Đạt | 8. Quản trị và ngân hàng câu hỏi | Giao diện Admin, thống kê, quản lý câu hỏi/người dùng, tìm ID, lọc, phân trang, khóa/mở tài khoản, ngân hàng đề và kiểm tra biểu thức. |

**Phân bổ phần nền tảng:** Nhật chủ trì xác thực kết nối và cấu hình chạy; Tiến chủ trì điều phối trận và tính đúng của thời gian; Long chủ trì kết nối WebSocket phía client, heartbeat/reconnect và quyền điều khiển theo phiên kết nối; Đạt chủ trì tổng hợp ERD, migration và dữ liệu khởi tạo. Mỗi người vẫn chịu trách nhiệm các trường dữ liệu thuộc nghiệp vụ của mình.

## 3. Công việc chi tiết của từng thành viên

### 3.1. Nhật — Tài khoản và phòng đấu

**Tài khoản**

1. Kiểm tra dữ liệu đăng ký: tên đăng nhập, email, mật khẩu và tên hiển thị; xử lý trùng tài khoản/email.
2. Băm và đối chiếu mật khẩu bằng BCrypt; không trả hash trong API hoặc WebSocket.
3. Cấp/kiểm tra JWT; đọc danh tính và quyền từ thông tin đã xác thực, không tin userId client tự gửi.
4. Kiểm tra tài khoản bị khóa và phiên hết hiệu lực; phối hợp Đạt khi khóa tài khoản qua Admin.
5. Hoàn thiện hồ sơ chỉ hiển thị Tên, Tên đăng nhập, Gmail; email chỉ trả cho chính tài khoản ở các phản hồi hồ sơ/phiên.
6. Hộp thoại đổi mật khẩu: mật khẩu hiện tại, mật khẩu mới và xác nhận; đổi thành công thu hồi JWT/vé WS cũ theo phiên xác thực, đóng kết nối và yêu cầu đăng nhập lại.
7. Tải ảnh PNG/JPEG bằng file, kiểm tra nội dung/kích thước, chuẩn hóa ảnh, lưu đường dẫn và xử lý thay ảnh.
8. Phân quyền USER/ADMIN; Admin chỉ có xếp hạng, quản trị và hồ sơ, không được tham gia chơi qua REST hoặc WS.
9. Phân biệt đăng xuất thông thường ở client với thu hồi phiên khi đổi mật khẩu; mô tả đúng hành vi hiện tại trong báo cáo.

**Phòng đấu**

1. Tạo phòng Classic/Speed, sinh mã và ghi người tạo làm chủ phòng.
2. Tham gia phòng bằng HTTP với mã phòng; từ chối mã sai, phòng đã đầy hoặc không còn chờ.
3. Giới hạn hai người; kiểm tra một người không đồng thời tham gia các hoạt động không tương thích.
4. Gửi sẵn sàng/hủy sẵn sàng qua WS; server xác định phòng từ tài khoản.
5. Chỉ chủ phòng được yêu cầu bắt đầu; phối hợp Tiến kiểm tra đủ hai người và cùng sẵn sàng.
6. Rời phòng chờ, chuyển chủ nếu còn người; đóng phòng khi không còn thành viên.
7. Sau trận, phối hợp Tiến đặt lại trạng thái sẵn sàng để chơi tiếp.

**Bàn giao:** màn hình tài khoản/hồ sơ/phòng; API xác thực và phòng; kiểm tra quyền; bộ kiểm thử tài khoản và phòng; hướng dẫn cấu hình local/LAN không chứa mật khẩu thật.

### 3.2. Tiến — Thi đấu, chấm điểm và kết quả

**Classic**

1. Chạy 10 câu, 20 giây/câu; hai người nhận cùng câu và cùng deadline.
2. Đúng +10; chỉ thưởng +5 cho người nhanh hơn khi cả hai đúng và chênh lệch thời gian **trên 50 ms**; chênh lệch bằng hoặc dưới 50 ms không thưởng.
3. Không tiết lộ đáp án/lời giải sớm; hiển thị kết quả lượt sau khi lượt đã đóng.
4. Hoàn thiện giao diện câu hỏi, lựa chọn, đồng hồ, điểm, trạng thái đã nộp và kết quả.

**Speed**

1. Thời lượng trận 120 giây; tối đa 15 giây/câu.
2. Hai người dùng cùng bộ đề/thứ tự nhưng có tiến độ riêng.
3. Đúng +10 và chuyển câu; sai −5 và chờ 3 giây theo server.
4. Hết thời gian trận khóa nhận đáp án; không tiết lộ đáp án/lời giải trong trận.

**Tính đúng và dữ liệu trận**

1. Kiểm tra mã trận, mã câu hỏi trong trận, lựa chọn, người tham gia và quyền kết nối.
2. Chỉ nhận đáp án hợp lệ đầu tiên của mỗi người/câu; không ghi đè khi client gửi lại.
3. Đo deadline và thời lượng ở server; không dùng thời gian client khai báo để chấm.
4. Điều phối đáp án, timeout và sự kiện kết nối đúng thứ tự; không để timeout vượt qua đáp án hợp lệ đã tiếp nhận trước đó.
5. Chấm mỗi lượt một lần, chốt trận một lần; dùng giao dịch/khóa/cập nhật có điều kiện theo mã hiện tại.
6. Lưu bản sao câu hỏi, đáp án, lời giải và cấu hình luật để sửa ngân hàng không làm đổi trận cũ.
7. Xác định thắng/thua/hòa, bỏ cuộc, VOID và INTERRUPTED theo luật đã chốt.
8. Với giải đấu: triển khai câu phụ và tiêu chí phân định; nếu vẫn hòa thì trả kết quả cần đấu lại để Đạt tạo lần thi đấu mới với bộ câu hỏi khác.
9. Chủ trì luật mất kết nối: hạn riêng 15 giây từng người; nếu cả hai đang mất kết nối thì không xử thắng ngay khi người thứ nhất hết hạn. Phải xét hạn người còn lại để phân biệt bỏ cuộc với VOID.
10. Khi restart, trận chưa chốt được ghi gián đoạn; không cập nhật Elo như một trận thắng/thua hợp lệ.

**Bàn giao:** giao diện và bộ xử lý Classic/Speed dùng chung cho phòng, Ranked, giải; kết quả trận đã lưu; kiểm thử luật, thời gian, cạnh tranh, gửi trùng và gián đoạn.

### 3.3. Long — Ranked, Elo, lịch sử và kết nối

**Ranked và Elo**

1. Đưa người đủ điều kiện vào hàng đợi; không cho vào hàng đợi trùng.
2. Tìm và hủy tìm qua WS; dọn người đã ngắt kết nối khỏi hàng đợi.
3. Mở rộng phạm vi Rating từ 100, tăng 50 mỗi 10 giây, tối đa 400 theo luật hiện tại.
4. Hai người phải cùng thỏa phạm vi của nhau; ghép đúng một lần và chuyển sang bộ xử lý Classic của Tiến.
5. Elo khởi tạo 1000, hệ số K=24; tính từ Rating trước trận và kết quả đã chốt.
6. Delta hai người đối dấu; cập nhật Rating và lịch sử Elo đúng một lần, trong cùng giao dịch chốt trận.
7. Ghép tự động Đối kháng và Đấu tốc độ đều tính Elo, dùng chung điểm xếp hạng; bỏ cuộc hợp lệ vẫn tính Elo. Phòng tự tạo/nhập mã, giải đấu, VOID và INTERRUPTED không đổi Elo. Không tính lại điểm cho các trận cũ.

**Xếp hạng và lịch sử**

1. Lấy danh sách xếp hạng theo Rating, đánh dấu tài khoản hiện tại và loại Admin khỏi danh sách thi đấu.
2. Lịch sử của chính người dùng: chế độ, loại trận, đối thủ, thời gian, kết quả, điểm và Elo khi có.
3. Chi tiết trận gồm bản sao câu hỏi/lời giải và các lượt; người ngoài không được đọc chi tiết.
4. Thống kê số trận, thắng, thua, hòa nhất quán với dữ liệu đã lưu; kiểm tra cách tính với VOID/INTERRUPTED theo hành vi đã thống nhất.

**Kết nối dùng chung**

1. Quản lý trạng thái kết nối phía client, heartbeat PING/PONG và ước lượng độ lệch đồng hồ; phối hợp Tiến khi hiển thị deadline.
2. Reconnect có khoảng chờ; lấy vé WS mới và nhận lại STATE, không tự gửi lại đáp án.
3. Bỏ STATE cũ dựa trên version; không ghi đè trạng thái mới bằng sự kiện cũ.
4. Tiếp quản tài khoản khi mở tab mới; chỉ kết nối hiện tại được điều khiển. Callback đóng tab cũ không được đánh dấu tab mới là mất kết nối.
5. Phối hợp Nhật khi vé/JWT hết hiệu lực hoặc tài khoản bị khóa; phối hợp Tiến khi kết nối/ngắt kết nối ảnh hưởng kết quả trận.

**Bàn giao:** Ranked, Elo, xếp hạng/lịch sử/thống kê, vòng đời kết nối, kiểm thử ghép trận và Elo một lần, kiểm thử reconnect/nhiều tab.

### 3.4. Đạt — Giải đấu, quản trị và ngân hàng đề

**Giải đấu**

1. Tạo giải 4/8 người, mã giải, tên giải và chủ giải.
2. Tham gia bằng mã; kiểm tra trùng đăng ký, đủ chỗ và trạng thái còn cho phép đăng ký.
3. Client chỉ thấy giải mình đã đăng ký, kể cả đã bị loại hoặc giải kết thúc; kiểm tra quyền đọc chi tiết ở server.
4. Giao diện Tạo và tham gia giải thực hiện tạo rồi đăng ký chủ giải; phân biệt thao tác tạo API với đăng ký tham gia.
5. Chia nhánh theo thứ tự đăng ký; 4 người có bán kết/chung kết, 8 người có thêm tứ kết.
6. Chỉ chủ giải được bắt đầu khi đủ điều kiện; tạo trận khi hai người đủ điều kiện trực tuyến và không bận hoạt động khác.
7. Dùng bộ xử lý Classic của Tiến; không viết một bộ chấm điểm giải riêng.
8. Chuyển người thắng đúng nhánh, đúng một lần; xác định và lưu nhà vô địch.
9. Khi cần đấu lại, lưu lần thi đấu mới trong cùng cặp và dùng bộ câu hỏi khác theo điều kiện ngân hàng.
10. Khi restart, chỉ cặp bị ảnh hưởng chuyển trạng thái chờ đấu lại; không tự thay đổi cặp chưa bắt đầu.

**Quản trị và câu hỏi**

1. Màn hình Admin: thống kê, quản lý câu hỏi và người dùng; phối hợp Nhật bảo vệ mọi API/lệnh theo quyền.
2. Câu hỏi: nội dung, bốn lựa chọn, đáp án đúng, độ khó, lời giải và trạng thái.
3. Thêm/sửa/ẩn câu hỏi; kiểm tra biểu thức toán và sự nhất quán giữa đáp án với lời giải.
4. Không xóa dữ liệu làm mất lịch sử; ẩn câu hỏi không làm đổi bản sao đề đã dùng.
5. Hiện ID đầu bảng; tìm câu hỏi theo ID/nội dung, lọc độ khó/trạng thái.
6. Người dùng: tìm theo ID/tên/tài khoản, lọc vai trò/trạng thái, khóa/mở; không tự khóa Admin đang sử dụng.
7. Phân trang cả hai danh sách: 10/25/50/100/Tất cả, lấy và đếm tại server; chọn số dòng bên trái, chuyển trang ở giữa, không có dòng Hiển thị … kết quả.
8. Ngân hàng đề khởi tạo khi rỗng; kiểm tra dữ liệu, độ khó và khả năng cung cấp câu cho các chế độ.
9. Tổng hợp ERD và migration với nhóm; không sửa migration đã áp dụng, không tự thêm/xóa bảng ngoài phạm vi được thống nhất.

**Bàn giao:** giao diện giải/nhánh đấu/Admin; API giải và quản trị; ngân hàng đề; ERD/migration; kiểm thử giải 4/8 người, quản trị, lọc/phân trang và đấu lại.

## 4. Phân công giao thức và thao tác

HTTP và WebSocket đều chạy trên TCP; JSON là định dạng dữ liệu, JWT là token xác thực.

| Chức năng/luồng | Giao thức thực tế | Chủ trì | Phối hợp |
|---|---|---|---|
| Đăng ký/đăng nhập | HTTP POST `/api/auth/register`, `/api/auth/login` | Nhật | — |
| Hồ sơ, đổi mật khẩu, tải ảnh | HTTP GET/PUT `/api/me`; POST `/api/me/password`, `/api/me/avatar` | Nhật | Long: xử lý kết nối hết phiên |
| Cấp vé WS một lần | HTTP POST `/api/auth/ws-ticket`, sau đó WS `/ws?ticket=…` | Nhật: xác thực | Long: vòng đời kết nối |
| Tạo/vào/rời phòng | HTTP POST `/api/rooms`, `/api/rooms/join`, `/api/rooms/leave` | Nhật | Tiến |
| Sẵn sàng | WS `SAN_SANG` | Nhật | Tiến: điều kiện bắt đầu |
| Bắt đầu trận | WS `BAT_DAU_TRAN` | Tiến | Nhật: quyền chủ phòng |
| Nộp đáp án Classic/Speed | WS `GUI_DAP_AN` | Tiến | — |
| Tìm/hủy tìm Ranked | WS `TIM_TRAN`, `HUY_TIM_TRAN` | Long | Tiến: tạo trận |
| Bỏ cuộc, đóng kết quả | WS `BO_CUOC`, `CLEAR_RESULT` | Tiến | Long: Elo; Đạt: chuyển nhánh |
| Trạng thái và heartbeat | HTTP GET `/api/state`; WS `GET_STATE`, `PING`/`PONG`, `STATE` | Tiến: dữ liệu/trạng thái trận | Long: kết nối và tiếp nhận |
| Xếp hạng | HTTP GET `/api/rankings` | Long | — |
| Lịch sử/chi tiết trận | HTTP GET `/api/matches`, `/api/matches/{id}` | Long | Tiến: dữ liệu đã lưu; Nhật: xác thực |
| Tạo/tham gia/bắt đầu giải | HTTP POST `/api/tournaments`, `/api/tournaments/join`, `/api/tournaments/{id}/start` | Đạt | Tiến |
| Danh sách/chi tiết giải | HTTP GET `/api/tournaments`, `/api/tournaments/{id}`; WS `TOURNAMENT_UPDATED` | Đạt | Long: nhận thông báo |
| Câu hỏi Admin | HTTP GET/POST `/api/admin/questions`; PUT/DELETE `/api/admin/questions/{id}` | Đạt | Nhật: quyền Admin |
| Người dùng/thống kê Admin | HTTP GET `/api/admin/users`, `/api/admin/stats`; PUT `/api/admin/users/{id}/status` | Đạt | Nhật: khóa/quyền; Long: đóng kết nối |

Không thay tên lệnh, trường dữ liệu hoặc mã lỗi một phía. Chi tiết payload theo `docs/PROTOCOL.md` và controller/handler đang chạy; cập nhật đồng thời tài liệu khi giao thức thay đổi.

## 5. Phân công cơ sở dữ liệu

| Bảng | Chủ trì nghiệp vụ | Phối hợp và ranh giới |
|---|---|---|
| `nguoi_dung` | Nhật | Long: Rating; Đạt: lọc vai trò, quản lý trạng thái theo quyền. Không ghi đè mật khẩu/phiên khi sửa trường khác. |
| `phong_choi` | Nhật | Tiến: liên kết vòng đời phòng với trận. |
| `thanh_vien_phong` | Nhật | Tiến: đủ người/sẵn sàng khi bắt đầu. |
| `tran_dau` | Tiến | Long: Ranked/Elo; Đạt: liên kết cặp giải và lần đấu lại. |
| `nguoi_choi_tran` | Tiến | Long: Rating trước/sau và đọc lịch sử. |
| `cau_hoi_tran` | Tiến | Đạt: cung cấp ngân hàng; bản sao trận không bị sửa theo ngân hàng. |
| `luot_cau_hoi` | Tiến | Long: đọc để hiển thị chi tiết lịch sử. |
| `lich_su_xep_hang` | Long | Tiến: ghi trong giao dịch chốt Ranked. |
| `giai_dau` | Đạt | Tiến: kết quả thi đấu. |
| `thanh_vien_giai_dau` | Đạt | Nhật: danh tính/quyền; kiểm tra đăng ký khi đọc giải. |
| `cap_dau_giai` | Đạt | Tiến: tạo/chốt trận và xác định cần đấu lại. |
| `cau_hoi` | Đạt | Tiến: chọn đề và tạo bản sao khi thi đấu. |

Đạt tổng hợp thay đổi schema, nhưng chủ trì nghiệp vụ phải kiểm tra trường, ràng buộc và truy vấn mình sử dụng. Các thay đổi schema dùng migration mới; không sửa V1/V2 đã áp dụng. Cấu hình DB local được giữ riêng trên từng máy.

## 6. Ranh giới tích hợp bắt buộc

### 6.1. Nhật → Tiến: từ phòng chờ sang thi đấu

- Nhật cung cấp phòng, chế độ, chủ phòng, hai thành viên và trạng thái sẵn sàng.
- Tiến kiểm tra lại các điều kiện trên server, chiếm chỗ người chơi và tạo trận đúng một lần.
- Sau trận, Tiến phối hợp Nhật cập nhật phòng và đặt lại trạng thái sẵn sàng.

### 6.2. Long → Tiến: từ hàng đợi sang Ranked

- Long chọn hai người đã xác thực, trực tuyến, đủ điều kiện và không bận; loại khỏi hàng đợi khi ghép thành công.
- Tiến tạo Classic có loại trận Ranked và dùng cùng bộ xử lý thời gian/chấm điểm.
- Không để hai tác vụ ghép trận cùng sử dụng một người chơi.

### 6.3. Tiến ↔ Long: chốt kết quả và Elo

- Tiến cung cấp trạng thái kết thúc, loại trận, người thắng hoặc hòa, lý do kết thúc và dữ liệu từng người.
- Long phụ trách công thức và điều kiện Elo; tích hợp phần ghi Rating/lịch sử vào **cùng giao dịch chốt trận**.
- Không để UI, callback nhận WS hoặc một tác vụ chạy sau trận tự cộng Elo lần nữa.
- Đọc lại kết quả, gửi trùng lệnh hoặc reconnect không làm thay đổi điểm/Elo đã chốt.

### 6.4. Tiến ↔ Đạt: trận giải và chuyển nhánh

- Đạt cung cấp cặp giải và hai người; Tiến dùng bộ xử lý Classic chung.
- Tiến phân định trận hoặc báo cần đấu lại; Đạt cập nhật nhánh/lần thi đấu theo kết quả đó.
- Việc chốt trận và chuyển nhánh phải giữ tính nhất quán; gọi lại không tạo hai người thắng hoặc hai trận kế tiếp.

### 6.5. Nhật ↔ Đạt: quyền và khóa tài khoản

- Nhật cung cấp cơ chế xác thực, quyền và kiểm tra trạng thái tài khoản.
- Đạt cung cấp thao tác quản trị, kiểm tra quyền trước khi đổi dữ liệu và không cho tự khóa Admin đang dùng.
- Khóa tài khoản phải có hiệu lực ở yêu cầu tiếp theo và xử lý kết nối đang mở theo mã hiện tại; ẩn nút ở client không thay thế kiểm tra server.

### 6.6. Nhật ↔ Long ↔ Tiến: kết nối và mất mạng

- Nhật chịu trách nhiệm tính hợp lệ của JWT/vé/phiên tài khoản.
- Long quản lý kết nối, quyền tiếp quản, heartbeat/reconnect và thông báo trạng thái đường truyền.
- Tiến quyết định tác động lên trận: đồng hồ vẫn chạy, hạn reconnect, bỏ cuộc, VOID và giới hạn nộp đáp án.
- Hai người mất mạng được theo dõi bằng hai deadline; kiểm thử cả trường hợp lệch thời điểm mất mạng.

## 7. Phân vùng mã nguồn hiện tại và quy tắc sửa file

Đây là cách phối hợp với cấu trúc hiện có, không yêu cầu viết lại toàn bộ kiến trúc trước khi tiếp tục.

| Khu vực mã | Người chủ trì | Quy tắc phối hợp |
|---|---|---|
| `AccountService`, `AvatarService`, `security/*`, `UserRepository` | Nhật | Đạt phối hợp khóa/quyền; Long phối hợp vé/phiên WS. |
| `ProfilePanel.jsx`, `profile.css`, phần tài khoản/phòng trong `App.jsx` | Nhật | Giao diện hồ sơ giữ đúng ba trường thông tin và hộp thoại mật khẩu. |
| `Rules`, `ClockSource`, `ArenaSocketHandler`; phần runtime/game trong `ArenaService` | Tiến | Long rà Elo/phạm vi ghép trong Rules; Nhật/Đạt đề xuất thay đổi lệnh thuộc nghiệp vụ của mình. |
| `useArena.js`, `ConnectionHub`; phần Ranked, xếp hạng/lịch sử | Long | Nhật rà xác thực/vé; Tiến rà điều phối và dữ liệu trận; không thay đổi quyền kết nối một phía. |
| `TournamentsPanel.jsx`, `AdminPanel.jsx`, `MathExpression`, `QuestionRepository` | Đạt | Tiến rà đề dùng cho trận và kết quả cặp giải. |
| `ApiController`, `Views`, `ApiErrorHandler` | Theo endpoint/DTO thuộc chức năng | Nhật tổng hợp xác thực, quyền và cấu trúc lỗi; không sửa endpoint/DTO của người khác mà chưa thống nhất. |
| `PersistenceService` | Theo nhóm hàm/bảng ở mục 5 | Tiến tổng hợp phần chốt trận; Long kiểm tra Elo; Đạt kiểm tra nhánh; Nhật kiểm tra tài khoản/phòng. |
| `BootstrapService`, migration, ERD | Đạt tổng hợp | Nhật phụ trách khởi tạo Admin; Tiến phụ trách recovery; các thành viên kiểm tra dữ liệu nghiệp vụ của mình. |
| `App.jsx`, `Common.jsx`, `styles.css`, `styles-account-admin.css` | Chủ chức năng, sửa từng phạm vi nhỏ | Tách component/CSS khi cần; thay đổi UI chung cần kiểm tra các màn hình khác. |
| `pom.xml`, `package.json`, cấu hình Vite/Spring, script chạy | Nhật tổng hợp | Cả nhóm thống nhất trước khi đổi cổng, dependency hoặc cách khởi động. |
| Rà soát luồng tích hợp | Chủ chức năng | Tiến điều phối game, Nhật tài khoản, Long Ranked/mạng, Đạt giải/Admin. |

Tên service/component mới nếu tách sau này là quyết định triển khai của nhóm, không được ghi là file đã có khi chưa tạo.

**Quy tắc Git:** mỗi người làm nhánh riêng, commit mô tả thay đổi thật, thay đổi nhỏ theo chức năng. Trước khi sửa file chung phải thống nhất phạm vi; người tích hợp không nhận các bản chép đè toàn bộ file. Không đưa `.env.local`, token, mật khẩu hoặc thư mục upload vào Git. Không sửa `INSTRUCTION.md` của starter.

## 8. Tiêu chí kiểm thử và nghiệm thu

| Nhóm kịch bản | Kết quả phải kiểm tra | Chủ trì | Kiểm tra chéo |
|---|---|---|---|
| Tài khoản | Đăng ký/đăng nhập đúng; dữ liệu sai/trùng bị từ chối; không lộ hash/email riêng trong dữ liệu công khai. | Nhật | Đạt |
| Hồ sơ | Đúng ba trường; chọn/lưu/hủy ảnh; mật khẩu không hiện sẵn; đổi thành công thu hồi phiên cũ. | Nhật | Long |
| Phòng | Mã đúng/sai, đầy phòng, sẵn sàng, chỉ chủ bắt đầu, rời/chuyển chủ và chơi lại. | Nhật | Tiến |
| Classic | 10 câu, deadline, +10, chỉ thưởng khi cả hai đúng; kiểm tra dưới/bằng/trên 50 ms. | Tiến | Nhật |
| Speed | Tiến độ riêng, 120 giây, hạn từng câu, −5 và chờ 3 giây; khóa đáp án khi hết trận. | Tiến | Long |
| Cạnh tranh và chống trùng | Nộp hai lần/đồng thời, sai mã câu, ngoài trận, đúng mốc deadline; chỉ nhận/chấm/chốt một lần. | Tiến | Long |
| Ranked | Hai phạm vi cùng phù hợp, mở rộng phạm vi, hủy tìm, ngắt kết nối, không ghép trùng. | Long | Tiến |
| Elo | Công thức, thắng/thua/hòa, bỏ cuộc hợp lệ, không đổi ở chế độ khác, gọi chốt lại không cộng lần nữa. | Long | Tiến |
| Lịch sử/xếp hạng | Dữ liệu thật, đúng người, quyền chi tiết, bản sao đề giữ nguyên, không có Admin trong xếp hạng. | Long | Nhật |
| Giải 4/8 người | Đủ nhánh, đủ người, điều kiện bắt đầu, chuyển vòng đúng, vô địch; chỉ xem giải đã đăng ký. | Đạt | Tiến |
| Câu phụ/đấu lại | Tối đa số câu phụ theo luật, tiêu chí phân định, tạo lần đấu lại và bộ câu hỏi khác. | Tiến | Đạt |
| Admin/ngân hàng | USER bị chặn; thêm/sửa/ẩn; ID, lọc đồng thời, đủ dữ liệu, phân trang, khóa/mở đúng tài khoản. | Đạt | Nhật |
| Reconnect/nhiều tab | Vé mới, giữ đáp án đã nhận, không tự nộp lại, tab cũ mất quyền, callback cũ không ngắt tab mới. | Long | Nhật, Tiến |
| Hai người mất mạng | Hạn riêng, chưa chốt sai ở mốc giữa hai hạn; quay lại đúng hạn hoặc cả hai quá hạn cho kết quả đúng. | Tiến | Long |
| Restart | Trận chưa chốt thành gián đoạn, không đổi Elo; chỉ cặp giải bị ảnh hưởng chờ đấu lại. | Tiến | Đạt, Long |
| LAN | Hai thiết bị thật cùng mạng đăng nhập, tạo/vào phòng và trao đổi WS; IP/origin/cổng đúng. | Nhật | Cả nhóm |

Mỗi người rà soát luồng thuộc chức năng của mình. Khi tích hợp, chạy build backend/frontend và đối chiếu các thao tác với luật đã thống nhất.

Bảng trên là tiêu chí nghiệm thu theo chức năng; chỉ ghi hoàn thành khi có kết quả thực tế tương ứng trên máy tính.

## 9. Trình tự phối hợp

| Giai đoạn | Nhật | Tiến | Long | Đạt | Đầu ra chung |
|---|---|---|---|---|---|
| 1. Rà soát nền tảng | Xác thực, quyền, cấu hình chạy | Luật/thời gian và trạng thái trận | Payload, kết nối, dữ liệu Rating | ERD, ngân hàng, nhánh giải | Chốt API, WS, schema và ranh giới sửa file. |
| 2. Hoàn thiện từng phần | Tài khoản/phòng | Classic/Speed/kết quả | Ranked/Elo/lịch sử | Giải/Admin | Mỗi phần có giao diện, server, dữ liệu và kịch bản tự kiểm tra. |
| 3. Tích hợp | Phòng → trận; quyền → Admin | Bộ xử lý trận chung | Ranked → trận; kết quả → Elo | Cặp giải → trận → vòng sau | Chạy được luồng xuyên suốt, không có hai nơi tự chốt cùng dữ liệu. |
| 4. Kiểm tra lỗi và LAN | Phiên, quyền, ảnh, cấu hình mạng | Deadline, gửi trùng, hai hạn mất mạng | Reconnect, tab, ghép/Elo | Đấu lại, restart nhánh, lọc/phân trang | Ghi lỗi, sửa lỗi, kiểm tra lại phần bị ảnh hưởng; lưu minh chứng thật. |
| 5. Bàn giao/bảo vệ | Tài liệu tài khoản/phòng và cách chạy | Luật, điều phối, chấm/lưu | Ranked/Elo/mạng/lịch sử | Giải/Admin/ERD | Mã nguồn thống nhất, báo cáo, slide và demo. |

Ngày hoàn thành cụ thể do nhóm chốt theo hạn nộp thực tế; không gán tỷ lệ phần trăm tiến độ nếu chưa có tiêu chí và minh chứng tương ứng.

## 10. Sản phẩm mỗi thành viên phải bàn giao

| Sản phẩm | Yêu cầu |
|---|---|
| Mã nguồn | Chạy được trên bản tích hợp; giao diện, backend và dữ liệu thống nhất; commit phản ánh thay đổi thực tế. |
| Mô tả chức năng | Đầu vào, điều kiện, luồng chính, lỗi và kết quả; sơ đồ khi giúp giải thích rõ hơn. |
| Giao thức | Endpoint/phương thức hoặc WS type, payload, phản hồi, lỗi và quyền truy cập. |
| Thiết kế dữ liệu | Bảng/trường/ràng buộc liên quan và thời điểm ghi; chỉ rõ thao tác dùng chung với người khác. |
| Kiểm thử | Kịch bản thành công, dữ liệu sai, mất quyền/trùng lệnh và lỗi liên quan; kết quả chạy thực tế. |
| Minh chứng | Ảnh/video/log đã loại mật khẩu/token; tài khoản QA và dữ liệu kiểm thử có thể đối chiếu. |
| Nội dung bảo vệ | Giải thích được luồng từ client đến server/DB, lý do chọn giao thức và cách ngăn lỗi của phần mình. |

## 11. Phân công trình bày và demo

| Thành viên | Nội dung trình bày | Demo chính | Câu hỏi phải giải thích được |
|---|---|---|---|
| Nhật | Kiến trúc chạy local/LAN, tài khoản, quyền và phòng | Đăng nhập hai tài khoản, hồ sơ, tạo/vào phòng, sẵn sàng | JWT khác vé WS thế nào? Vì sao chặn quyền ở server? IP LAN khác localhost thế nào? |
| Tiến | Vòng đời Classic/Speed, thời gian và chấm điểm | Một lượt Classic, Speed sai bị phạt, đáp án trùng/timeout, kết quả | Vì sao client không tự chấm? Mốc 50 ms? Xử lý cạnh tranh và hai deadline mất mạng thế nào? |
| Long | Ranked, Elo, lịch sử và duy trì kết nối | Tìm trận, Rating trước/sau, xem lịch sử, reconnect/tab mới | Ghép hai phạm vi ra sao? Vì sao Elo chỉ cập nhật một lần? Callback tab cũ được chặn thế nào? |
| Đạt | Giải đấu, Admin, ngân hàng và ERD | Giải 4 người, nhánh/vô địch, tìm/lọc/sửa/ẩn câu hỏi, khóa tài khoản QA | Vì sao dùng bản sao đề? Một cặp có nhiều lần thi thế nào? Vì sao phân trang ở server? |

Tiến chuẩn bị luồng điều phối demo tích hợp; Nhật kiểm tra máy/cổng/origin; Long chuẩn bị tài khoản và tình huống mạng/Rating; Đạt chuẩn bị giải, ngân hàng và dữ liệu Admin QA. Cả nhóm chạy thử trước buổi bảo vệ và biết giải thích các điểm bàn giao giữa chức năng.

## 12. Đoạn phân công ngắn dùng trong báo cáo

> Nhóm phân công theo tám nhóm chức năng. Nhật phụ trách quản lý tài khoản và phòng đấu; Tiến phụ trách thi đấu Classic/Speed, chấm điểm và kết quả; Long phụ trách ghép trận Ranked, Elo, bảng xếp hạng, lịch sử và hỗ trợ duy trì kết nối; Đạt phụ trách giải đấu 4/8 người, quản trị và ngân hàng câu hỏi. Mỗi thành viên chịu trách nhiệm giao diện, xử lý server, dữ liệu, kiểm thử và tài liệu của phần được giao. Các phần xác thực, WebSocket, chốt trận, Elo và chuyển nhánh được tích hợp theo giao thức chung, kiểm tra chéo và ghi nhận đóng góp thực tế.
