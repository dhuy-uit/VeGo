package com.vego.backend.auth;

import com.vego.backend.config.AppProperties;
import com.vego.backend.user.User;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;

/**
 * Gửi email hướng dẫn lấy lại mật khẩu (qua Gmail hoặc SMTP bất kỳ). Thư có hai bản: chữ thuần và HTML có nút bấm.
 * Nếu chưa cấu hình SMTP (SPRING_MAIL_HOST + SPRING_MAIL_USERNAME + SPRING_MAIL_PASSWORD) thì chỉ ghi link ra log.
 * Gmail luôn gửi thư với địa chỉ của chính tài khoản đăng nhập SMTP, nên nếu MAIL_FROM còn là giá trị mặc định
 * (@vego.local) thì dùng luôn địa chỉ Gmail đó làm người gửi.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    static final String SUBJECT = "VéGo - Hướng dẫn lấy lại mật khẩu";
    private static final String DEFAULT_FROM_DOMAIN = "@vego.local";

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final boolean configured;

    public MailService(ObjectProvider<JavaMailSender> mailSender, AppProperties props,
                       @Value("${spring.mail.host:}") String mailHost,
                       @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSender = mailSender;
        this.from = fromAddress(props.mail().from(), mailUsername);
        this.configured = isConfigured(mailHost, mailUsername);
        if (!configured) {
            log.warn("Chưa cấu hình email (SPRING_MAIL_HOST / SPRING_MAIL_USERNAME / SPRING_MAIL_PASSWORD): "
                    + "hướng dẫn lấy lại mật khẩu chỉ được ghi vào log, khách sẽ không nhận được thư.");
        }
    }

    @Async
    public void sendPasswordReset(User user, String link, long minutes) {
        JavaMailSender sender = configured ? mailSender.getIfAvailable() : null;
        if (sender == null) {
            log.info("[Chưa cấu hình email] Link khôi phục mật khẩu cho {}: {}", user.getEmail(), link);
            return;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            compose(message, from, user.getEmail(), user.givenName(), link, minutes);
            sender.send(message);
            log.info("Đã gửi email lấy lại mật khẩu tới {}", mask(user.getEmail()));
        } catch (Exception e) {
            log.error("Không gửi được email lấy lại mật khẩu tới {}: {}", mask(user.getEmail()), e.getMessage());
            log.info("Link khôi phục mật khẩu cho {}: {}", user.getEmail(), link);
        }
    }

    // ---------- nội bộ ----------

    static boolean isConfigured(String host, String username) {
        if (host == null || host.isBlank()) return false;
        // Gmail bắt buộc đăng nhập; thiếu tài khoản thì coi như chưa cấu hình thay vì gửi rồi báo lỗi xác thực
        return !(host.toLowerCase().endsWith("gmail.com") && (username == null || username.isBlank()));
    }

    static String fromAddress(String configuredFrom, String username) {
        boolean isDefault = configuredFrom == null || configuredFrom.isBlank()
                || configuredFrom.toLowerCase().contains(DEFAULT_FROM_DOMAIN);
        if (isDefault && username != null && username.contains("@")) return "VéGo <" + username.trim() + ">";
        return configuredFrom;
    }

    /** Soạn thư (UTF-8, có cả bản chữ thuần và HTML). Tách riêng để kiểm thử mà không cần máy chủ SMTP. */
    static void compose(MimeMessage message, String from, String to, String name, String link, long minutes)
            throws Exception {
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(sender(from));
        helper.setTo(to);
        helper.setSubject(SUBJECT);
        helper.setText(plainBody(name, link, minutes), htmlBody(name, link, minutes));
    }

    /** "VéGo <a@gmail.com>" → địa chỉ có tên hiển thị mã hóa UTF-8 (để tên có dấu không bị lỗi font). */
    private static InternetAddress sender(String from) throws Exception {
        InternetAddress parsed = InternetAddress.parse(from, false)[0];
        return toUtf8(parsed.getAddress(), parsed.getPersonal());
    }

    private static InternetAddress toUtf8(String address, String personal) throws UnsupportedEncodingException {
        return new InternetAddress(address, personal, "UTF-8");
    }

    private static String plainBody(String name, String link, long minutes) {
        return """
                Chào %s,

                Bạn (hoặc ai đó) vừa yêu cầu lấy lại mật khẩu tài khoản VéGo. Hãy làm theo các bước sau:

                1. Mở liên kết bên dưới (có hiệu lực %d phút, chỉ dùng được một lần):
                   %s

                2. Nhập mật khẩu mới rồi bấm "Cập nhật mật khẩu".

                3. Quay lại ứng dụng VéGo và đăng nhập bằng mật khẩu mới.

                Nếu không phải bạn yêu cầu, hãy bỏ qua email này, mật khẩu hiện tại của bạn vẫn an toàn.

                VéGo - Đặt vé dễ dàng, an tâm mọi hành trình.
                """.formatted(name, minutes, link);
    }

    private static String htmlBody(String name, String link, long minutes) {
        String safeName = HtmlUtils.htmlEscape(name);
        String safeLink = HtmlUtils.htmlEscape(link);
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;background:#f4f8f8;padding:24px">
                <div style="max-width:480px;margin:0 auto;background:#ffffff;border-radius:12px;padding:28px;color:#1c2b2b">
                <div style="font-size:22px;font-weight:bold;color:#007F78;margin-bottom:16px">VéGo</div>
                <p style="margin:0 0 12px">Chào %s,</p>
                <p style="margin:0 0 16px">Bạn (hoặc ai đó) vừa yêu cầu lấy lại mật khẩu tài khoản VéGo. Làm theo các bước sau:</p>
                <ol style="margin:0 0 20px;padding-left:20px;line-height:1.6">
                <li>Bấm nút bên dưới (có hiệu lực %d phút, chỉ dùng được một lần).</li>
                <li>Nhập mật khẩu mới rồi bấm <b>Cập nhật mật khẩu</b>.</li>
                <li>Quay lại ứng dụng VéGo và đăng nhập bằng mật khẩu mới.</li>
                </ol>
                <p style="text-align:center;margin:0 0 20px">
                <a href="%s" style="display:inline-block;background:#007F78;color:#ffffff;text-decoration:none;font-weight:bold;padding:12px 24px;border-radius:8px">Đặt lại mật khẩu</a>
                </p>
                <p style="margin:0 0 6px;font-size:13px;color:#566">Nếu nút không bấm được, hãy sao chép liên kết này vào trình duyệt:</p>
                <p style="margin:0 0 20px;font-size:13px;word-break:break-all"><a href="%s" style="color:#007F78">%s</a></p>
                <p style="margin:0;font-size:13px;color:#566">Nếu không phải bạn yêu cầu, hãy bỏ qua email này, mật khẩu hiện tại của bạn vẫn an toàn.</p>
                </div>
                </div>
                """.formatted(safeName, minutes, safeLink, safeLink, safeLink);
    }

    /** an***@gmail.com — chỉ để ghi log, không lộ trọn địa chỉ. */
    static String mask(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        if (at <= 1) return email;
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }
}
