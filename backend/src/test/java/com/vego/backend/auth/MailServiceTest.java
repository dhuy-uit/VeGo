package com.vego.backend.auth;

import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Thư lấy lại mật khẩu: nội dung, người gửi (Gmail) và điều kiện bật gửi thật. Không cần máy chủ SMTP. */
class MailServiceTest {

    private static final String LINK = "https://vego.example/reset-password.html?token=abc_DEF-123";

    @Test
    void composesPlainAndHtmlWithResetLink() throws Exception {
        MimeMessage message = new JavaMailSenderImpl().createMimeMessage();
        MailService.compose(message, "VéGo <vego.app@gmail.com>", "khach@gmail.com", "Minh <Anh>", LINK, 15);
        message.saveChanges();

        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertThat(from.getAddress()).isEqualTo("vego.app@gmail.com");
        assertThat(from.getPersonal()).isEqualTo("VéGo");
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("khach@gmail.com");
        assertThat(message.getSubject()).isEqualTo(MailService.SUBJECT);

        List<String> plain = new ArrayList<>();
        List<String> html = new ArrayList<>();
        collect(message, plain, html);
        assertThat(plain).hasSize(1);
        assertThat(html).hasSize(1);
        assertThat(plain.get(0)).contains(LINK).contains("15 phút").contains("Chào Minh <Anh>");
        assertThat(html.get(0)).contains("href=\"" + LINK + "\"").contains("Đặt lại mật khẩu")
                // Tên khách được thoát ký tự HTML, không chèn được thẻ vào thư
                .contains("Minh &lt;Anh&gt;").doesNotContain("Minh <Anh>");
    }

    @Test
    void gmailAccountBecomesSenderWhenFromIsDefault() {
        assertThat(MailService.fromAddress("VéGo <no-reply@vego.local>", "ban@gmail.com"))
                .isEqualTo("VéGo <ban@gmail.com>");
        assertThat(MailService.fromAddress("Nhóm VéGo <nhom@vego.vn>", "ban@gmail.com"))
                .isEqualTo("Nhóm VéGo <nhom@vego.vn>");
        assertThat(MailService.fromAddress("VéGo <no-reply@vego.local>", ""))
                .isEqualTo("VéGo <no-reply@vego.local>");
    }

    @Test
    void sendsOnlyWhenSmtpIsConfigured() {
        assertThat(MailService.isConfigured("", "")).isFalse();
        assertThat(MailService.isConfigured(null, null)).isFalse();
        assertThat(MailService.isConfigured("smtp.gmail.com", "")).isFalse();
        assertThat(MailService.isConfigured("smtp.gmail.com", "ban@gmail.com")).isTrue();
        assertThat(MailService.isConfigured("smtp.example.com", "")).isTrue();
    }

    @Test
    void masksEmailInLogs() {
        assertThat(MailService.mask("minhanh@gmail.com")).isEqualTo("mi***@gmail.com");
        assertThat(MailService.mask("a@gmail.com")).isEqualTo("a@gmail.com");
    }

    private static void collect(Part part, List<String> plain, List<String> html) throws Exception {
        if (part.isMimeType("text/plain")) {
            plain.add((String) part.getContent());
        } else if (part.isMimeType("text/html")) {
            html.add((String) part.getContent());
        } else if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            for (int i = 0; i < multipart.getCount(); i++) collect(multipart.getBodyPart(i), plain, html);
        }
    }
}
