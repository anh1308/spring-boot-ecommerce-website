package com.fpoly.java5.services;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

@Service
public class MailerService {

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String host;

    @Value("${spring.mail.port:587}")
    private int port;

    @Value("${spring.mail.username:}")
    private String username;

    @Value("${spring.mail.password:}")
    private String password;

    /**
     * Gửi mã OTP xác nhận đặt lại mật khẩu qua Gmail
     * Không sử dụng mã HTML bên trong Service
     * @param toEmail Email người nhận
     * @param otp Mã OTP 6 chữ số
     * @return true nếu gửi email thành công qua Gmail, false nếu có lỗi (fallback in ra Console)
     */
    public boolean sendOtp(String toEmail, String otp) {
        // Luôn in mã OTP ra Console máy chủ để phục vụ kiểm thử và chấm bài Lab/ASM
        System.out.println("==================================================================");
        System.out.println("  [GENZ STUDIO - MÃ XÁC THỰC OTP ĐẶT LẠI MẬT KHẨU]");
        System.out.println("  Gửi đến tài khoản: " + toEmail);
        System.out.println("  MÃ OTP XÁC NHẬN: [" + otp + "]");
        System.out.println("  Thời gian hiệu lực: 5 phút");
        System.out.println("==================================================================");

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            System.out.println("[MailerService] Chưa cấu hình thông tin Gmail (username/password). Mã OTP hiển thị trên Console máy chủ.");
            return false;
        }

        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", String.valueOf(port));
            props.put("mail.smtp.ssl.trust", host);

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username.trim(), password.trim());
                }
            });

            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username, "GENZ STUDIO", StandardCharsets.UTF_8.name()));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject("[GENZ STUDIO] Mã OTP xác thực đặt lại mật khẩu: " + otp, StandardCharsets.UTF_8.name());

            String mailBody = "Xin chào " + toEmail + ",\n\n"
                    + "Bạn vừa yêu cầu lấy lại mật khẩu tại website GENZ STUDIO.\n"
                    + "Mã xác thực OTP của bạn là: " + otp + "\n\n"
                    + "Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho bất kỳ ai!\n\n"
                    + "Trân trọng,\n"
                    + "Ban quản trị GENZ STUDIO";

            message.setText(mailBody, StandardCharsets.UTF_8.name());

            Transport.send(message);
            System.out.println("[MailerService] Đã gửi mã OTP thành công đến Gmail: " + toEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[MailerService] Lỗi khi gửi email qua Gmail SMTP: " + e.getMessage());
            return false;
        }
    }
}
