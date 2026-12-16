package com.hotel.booking.notification;

import com.hotel.booking.config.OtpProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Gui email qua Gmail SMTP - muc 13.2 tai lieu thiet ke.
 *
 * sendOtpEmail() la @Async fire-and-forget (khong ai theo doi ket qua, chi
 * can khong lam cham request dang ky). Cac method con lai la DONG BO va
 * NEM LOI khi that bai, de NotificationService (goi cac method nay ben
 * trong method @Async cua chinh no) biet chinh xac de ghi NotificationLog
 * la SENT hay FAILED - xem NotificationService.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final OtpProperties otpProperties;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine, OtpProperties otpProperties) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.otpProperties = otpProperties;
    }

    @Async("mailExecutor")
    public void sendOtpEmail(String toEmail, String fullName, String otpCode) {
        try {
            Context context = new Context();
            context.setVariable("fullName", fullName);
            context.setVariable("otpCode", otpCode);
            context.setVariable("ttlMinutes", otpProperties.getTtlSeconds() / 60);

            String html = templateEngine.process("otp-email", context);
            send(toEmail, "[Hotel Booking] Ma xac thuc tai khoan cua ban", html);
        } catch (Exception e) {
            // Fire-and-forget: khong ai cho ket qua nen chi log, khong ném tiep.
            log.error("Gui email OTP that bai toi {}: {}", toEmail, e.getMessage(), e);
            try {
                String fallbackHtml = buildOtpFallbackHtml(fullName, otpCode);
                send(toEmail, "[Hotel Booking] Ma xac thuc tai khoan cua ban", fallbackHtml);
            } catch (MessagingException fallbackException) {
                log.error("Gui email OTP fallback that bai toi {}: {}", toEmail, fallbackException.getMessage(), fallbackException);
            }
        }
    }

    @Async("mailExecutor")
    public void sendPasswordResetOtpEmail(String toEmail, String fullName, String otpCode) {
        try {
            Context context = new Context();
            context.setVariable("fullName", fullName);
            context.setVariable("otpCode", otpCode);
            context.setVariable("ttlMinutes", otpProperties.getTtlSeconds() / 60);

            String html = templateEngine.process("password-reset-otp-email", context);
            send(toEmail, "[Hotel Booking] Ma OTP dat lai mat khau", html);
        } catch (Exception e) {
            log.error("Gui email OTP dat lai mat khau that bai toi {}: {}", toEmail, e.getMessage(), e);
            try {
                String fallbackHtml = buildOtpFallbackHtml(fullName, otpCode);
                send(toEmail, "[Hotel Booking] Ma OTP dat lai mat khau", fallbackHtml);
            } catch (MessagingException fallbackException) {
                log.error("Gui email OTP dat lai mat khau fallback that bai toi {}: {}",
                        toEmail, fallbackException.getMessage(), fallbackException);
            }
        }
    }

    public void sendBookingConfirmationEmail(String toEmail, String fullName, String bookingCode,
                                             String hotelName, String roomTypeName,
                                             LocalDate checkIn, LocalDate checkOut) throws MessagingException {
        Context context = new Context();
        context.setVariable("fullName", fullName);
        context.setVariable("bookingCode", bookingCode);
        context.setVariable("hotelName", hotelName);
        context.setVariable("roomTypeName", roomTypeName);
        context.setVariable("checkIn", checkIn);
        context.setVariable("checkOut", checkOut);

        String html = templateEngine.process("booking-confirm-email", context);
        send(toEmail, "[Hotel Booking] Xac nhan dat phong " + bookingCode, html);
    }

    public void sendPaymentSuccessEmail(String toEmail, String fullName, String bookingCode,
                                        BigDecimal amount) throws MessagingException {
        Context context = new Context();
        context.setVariable("fullName", fullName);
        context.setVariable("bookingCode", bookingCode);
        context.setVariable("amount", amount);

        String html = templateEngine.process("payment-success-email", context);
        send(toEmail, "[Hotel Booking] Thanh toan thanh cong cho don " + bookingCode, html);
    }

    private String buildOtpFallbackHtml(String fullName, String otpCode) {
        return "<html><body style=\"font-family: Arial, sans-serif; line-height: 1.6; color: #0f172a;\">"
                + "<h2>Xin chào " + org.springframework.web.util.HtmlUtils.htmlEscape(fullName) + "</h2>"
                + "<p>Đây là mã OTP để xác thực tài khoản của bạn:</p>"
                + "<div style=\"display: inline-block; padding: 16px 24px; font-size: 28px; font-weight: bold; letter-spacing: 8px; background: #f8f6f0; border: 1px solid #d4a853; border-radius: 10px;\">"
                + otpCode
                + "</div>"
                + "<p>Mã này có hiệu lực trong 5 phút.</p>"
                + "</body></html>";
    }

    private void send(String toEmail, String subject, String htmlBody) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
    }
}
