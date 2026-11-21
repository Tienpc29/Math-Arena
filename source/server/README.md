# Math Arena Server

JDK 17, Spring Boot 3.5.11, Maven 3.9.16, MySQL 8.x. Sao chép `.env.example` thành `.env.local`, điền thông tin DB, sau đó chạy `mvn.cmd spring-boot:run` hoặc `./mvnw.cmd spring-boot:run` từ thư mục này. Health: http://localhost:8080/api/health.

`mvn.cmd package` tạo JAR chạy bằng `java -jar target/math-arena-1.0.0-SNAPSHOT.jar` từ thư mục server để đọc `.env.local`.

Flyway quản lý migration; không sửa migration đã áp dụng. Hướng dẫn tài khoản Admin, API, LAN và xử lý lỗi ở [README gốc](../../README.md).
