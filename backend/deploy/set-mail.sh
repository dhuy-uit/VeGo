#!/usr/bin/env bash
# Bật gửi email lấy lại mật khẩu qua Gmail và khởi động lại api.
# Dùng:  sudo -u vego bash /opt/vego/backend/deploy/set-mail.sh ban@gmail.com "abcd efgh ijkl mnop"
# (mật khẩu ứng dụng Gmail: Tài khoản Google > Bảo mật > Xác minh 2 bước > Mật khẩu ứng dụng)
set -euo pipefail
if [ $# -lt 2 ]; then
  echo "Cách dùng: bash deploy/set-mail.sh <gmail> <mật khẩu ứng dụng 16 ký tự>" >&2
  exit 1
fi
cd "$(dirname "$0")/.."
GMAIL="$1"
APP_PASSWORD="${2// /}"   # mật khẩu ứng dụng Google hiện có dấu cách, trong .env phải viết liền
if [[ "$GMAIL" != *@* ]]; then echo "Địa chỉ Gmail không hợp lệ: $GMAIL" >&2; exit 1; fi
if [ ${#APP_PASSWORD} -ne 16 ]; then
  echo "Mật khẩu ứng dụng phải đủ 16 ký tự (hiện ${#APP_PASSWORD}). Đây không phải mật khẩu đăng nhập Gmail." >&2
  exit 1
fi
touch .env
# Xóa cấu hình mail cũ (nếu có) rồi ghi lại, tránh trùng dòng
sed -i '/^SPRING_MAIL_HOST=/d;/^SPRING_MAIL_USERNAME=/d;/^SPRING_MAIL_PASSWORD=/d;/^MAIL_FROM=/d' .env
{
  echo "SPRING_MAIL_HOST=smtp.gmail.com"
  echo "SPRING_MAIL_USERNAME=$GMAIL"
  echo "SPRING_MAIL_PASSWORD=$APP_PASSWORD"
  echo "MAIL_FROM=VéGo <$GMAIL>"
} >> .env
chmod 600 .env
docker compose --profile https up -d api
sleep 15
echo "--- Log email của api ---"
docker compose logs --tail 200 api 2>&1 | grep -iE "email|mail" | tail -5 || true
echo "Xong. Thử Quên mật khẩu trong app với email đã đăng ký; log sẽ có dòng 'Đã gửi email lấy lại mật khẩu'."
