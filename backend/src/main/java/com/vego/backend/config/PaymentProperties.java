package com.vego.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình cổng thanh toán ("app.payments").
 * simulate=true: mọi phương thức đi qua trang thanh toán mô phỏng của server (dùng khi demo / CI).
 */
@ConfigurationProperties(prefix = "app.payments")
public record PaymentProperties(boolean simulate, Vnpay vnpay) {

    /** bankCode: ngân hàng mở thẳng trên trang VNPay (vd NCB, thẻ test); trống hoặc ALL = để khách tự chọn. */
    public record Vnpay(String tmnCode, String hashSecret, String payUrl, String bankCode) {
        /** Mã ngân hàng mở thẳng, hoặc null nếu để khách tự chọn trên trang VNPay. */
        public String directBank() {
            if (bankCode == null) return null;
            String code = bankCode.trim().toUpperCase();
            return code.isEmpty() || code.equals("ALL") ? null : code;
        }

        public boolean configured() {
            return tmnCode != null && !tmnCode.isBlank() && hashSecret != null && !hashSecret.isBlank();
        }
    }
}
