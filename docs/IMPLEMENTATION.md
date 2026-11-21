# Các giai đoạn triển khai

| Giai đoạn | Phạm vi | Tiêu chí kiểm tra |
|---|---|---|
| 1. Nền tảng | Cấu trúc starter, Java/React, MySQL/Flyway, JWT | Health, migration, đăng ký/đăng nhập thật, không lộ hash |
| 2. Classic | Phòng hai người, ready/start, đề chung, chấm một lần | 10 câu, timeout, 50 ms, đáp án trùng/đồng thời, lịch sử |
| 3. Speed | Đề chung/thứ tự, tiến độ riêng, 120 giây, phạt 3 giây | Không chờ đối thủ, sai −5, hết giờ khóa nhận |
| 4. Ranked | Hàng đợi mở rộng, Elo K=24 | Không ghép trùng, hai phạm vi phù hợp, Elo giao dịch một lần |
| 5. Giải đấu | 4/8, nhánh cố định, câu phụ, đấu lại | Chuyển nhánh đúng một lần, tối đa 5 câu phụ, lưu các lần thi |
| 6. Quản trị/ổn định | Bank, hồ sơ, khóa, reconnect, restart, nhiều tab | Không lộ đề, không mất lịch sử, VOID/INTERRUPTED đúng |
| 7. Bàn giao | README, build, ảnh thật, kiểm thử local/LAN | Có kết quả kiểm tra và ghi rõ phần chưa kiểm chứng |

Các giai đoạn được tích hợp vào cùng mã nguồn desktop. Hướng dẫn build và chạy thực tế nằm trong README.

## Luồng bảo vệ gợi ý

1. Đọc README, giải thích Client–Server và vì sao dùng REST/WS.
2. Đăng ký hai tài khoản, tạo phòng, cùng sẵn sàng và thi đấu Classic.
3. Giải thích cơ chế từ chối đáp án trùng và UPDATE có điều kiện.
4. Demo Speed, phạt 3 giây; chỉ rõ cùng mã câu nhưng tiến độ riêng.
5. Tìm Ranked, xem Rating trước/sau và hai dòng lịch sử trong DB.
6. Demo giải 4 người với nhiều trình duyệt; chỉ quan hệ cặp–nhiều lần thi.
7. Ngắt mạng/reconnect; giải thích hạn riêng hai người và callback tab cũ.
8. Xem câu hỏi đã chụp và chứng minh sửa bank không đổi trận cũ.
9. Mỗi thành viên trình bày phần việc của mình và luồng tích hợp; commit phải phản ánh công việc thật.
