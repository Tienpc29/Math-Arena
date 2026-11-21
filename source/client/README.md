# Math Arena Client

Giao diện desktop bằng React, Vite và Tailwind; chiều rộng nội dung tối thiểu 1024 px. Từ thư mục này chạy `npm.cmd ci`, sau đó `npm.cmd run dev`; mở http://localhost:5173. Backend chạy trên cổng 8080.

Vite chuyển tiếp `/api` và `/ws` về backend, hỗ trợ chơi giữa các máy tính trong LAN. Build bằng `npm.cmd run build`. Hướng dẫn đầy đủ ở [README gốc](../../README.md).

`App.jsx`: màn hình và tương tác; `api.js`: HTTP/JWT; `useArena.js`: kết nối WebSocket, reconnect và tiếp quản; các file CSS định dạng giao diện desktop. Token lưu theo tab bằng sessionStorage.
