# VéGo — Truy cập và vận hành dự án từ máy ngoài nhóm (qua SSH, không dùng Cloud Shell)

Máy của bạn đăng nhập vào **server đang chạy của nhóm** với quyền như thành viên: xem log, sửa cấu hình,
truy vấn CSDL, khởi động lại, triển khai mã.

- Server: `vego-api-dhfhi.indonesiacentral.cloudapp.azure.com` (người dùng SSH: `vego`)
- Cần: Windows 10/11 (có sẵn `ssh`, `scp`, `tar`), Android Studio bản mới (hỗ trợ AGP 9.4), Postman.
- Từ file nộp bài: mã nguồn VeGo (`Source_Code`); khóa `vego_khach` và `tai_khoan.txt` (`Others`).

## 1. Cài khóa SSH
Chép file `vego_khach` vào thư mục VeGo, mở PowerShell tại thư mục đó:

    $KEY = "$HOME\.ssh\vego_khach"
    $SERVER = "vego@vego-api-dhfhi.indonesiacentral.cloudapp.azure.com"
    New-Item -ItemType Directory -Force "$HOME\.ssh"
    Move-Item vego_khach $KEY
    icacls $KEY /inheritance:r /grant:r "${env:USERNAME}:(R)"

## 2. Đăng nhập
    ssh -i $KEY $SERVER
Lần đầu gõ `yes`. Nếu mạng chặn cổng 22 thì đổi sang mạng khác.

## 3. Vận hành (trong phiên SSH)
    cd /opt/vego/backend
    docker compose --profile https ps                       # dịch vụ đang chạy
    docker compose --profile https logs --tail 50 api       # log API
    grep -o '^[A-Z_]*=' .env                                # tên các biến cấu hình
    docker compose --profile https exec db psql -U vego -d vego      # vào CSDL, gõ \q để thoát
    docker compose --profile https restart api              # khởi động lại API
Sửa cấu hình: `nano .env`, lưu, rồi `docker compose --profile https up -d api`.
Gõ `exit` để thoát. Đây là server thật: không xóa volume, không dùng `docker compose down -v`.

## 4. Triển khai mã mới nhất (trong phiên SSH)
    cd /opt/vego
    git pull
    cd backend
    docker compose --profile https up -d --build
    docker compose --profile https ps
Server kéo mã từ GitHub (`dhuy-uit/VeGo`, nhánh `main`) rồi build lại. Chờ cột STATUS của `api` hiện `healthy`.
Muốn đẩy thay đổi của riêng mình lên GitHub thì cần được nhóm cấp quyền cộng tác trên repo.

## 5. Web quản trị
- `https://vego-api-dhfhi.indonesiacentral.cloudapp.azure.com/admin`, đăng nhập theo `tai_khoan.txt`.
- Tài liệu API: `/swagger-ui.html` · Trạng thái: `/actuator/health`.

## 6. Ứng dụng Android
1. Android Studio → Open → thư mục VeGo. App đã trỏ sẵn tới server (`gradle.properties`).
2. Chọn máy ảo Android 10 trở lên → Run.
3. Đăng nhập `minhanh@gmail.com` / `vego123456`.
4. Đặt một vé. Thẻ thử VNPay NCB: `9704198526191432198`, `NGUYEN VAN A`, `07/15`, OTP `123456`.

## 7. Kiểm thử API bằng Postman
1. Import `backend/postman/VeGo.postman_collection.json` và `backend/postman/VeGo-Khach.postman_environment.json`.
2. Trong environment, điền `adminEmail`, `adminPassword` theo `tai_khoan.txt`.
3. Settings → General → Working directory: trỏ tới `backend/postman`.
4. Chuột phải collection → Run, chạy theo đúng thứ tự.
