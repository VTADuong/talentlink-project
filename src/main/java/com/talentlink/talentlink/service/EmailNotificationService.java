package com.talentlink.talentlink.service;

import com.talentlink.talentlink.config.AsyncConfig;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Dịch vụ gửi email bất đồng bộ (@Async) qua Spring Mail tới MailHog (Task T4E7AC0):
 * - Gửi email mã OTP quên mật khẩu bằng template Thymeleaf (templates/email/otp-reset-password.html).
 * - Gửi email thông báo luồng phỏng vấn bằng template Thymeleaf (templates/email/interview-notification.html).
 * - Sử dụng UTF-8 HTML MIME chuẩn và bắt lỗi SMTP an toàn để không làm gián đoạn luồng nghiệp vụ chính.
 */
@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final DateTimeFormatter OTP_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter INTERVIEW_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static final String OTP_TEMPLATE = "email/otp-reset-password";
    public static final String INTERVIEW_TEMPLATE = "email/interview-notification";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final boolean mailEnabled;
    private final String fromAddress;
    private final String baseUrl;

    @Autowired
    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            TemplateEngine templateEngine,
            @Value("${app.mail.enabled:true}") boolean mailEnabled,
            @Value("${app.mail.from:no-reply@talentlink.local}") String fromAddress,
            @Value("${app.mail.base-url:http://localhost:8080}") String baseUrl) {
        this(mailSenderProvider.getIfAvailable(), templateEngine, mailEnabled, fromAddress, baseUrl);
    }

    public EmailNotificationService(
            JavaMailSender mailSender,
            TemplateEngine templateEngine,
            boolean mailEnabled,
            String fromAddress,
            String baseUrl) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.mailEnabled = mailEnabled;
        this.fromAddress = (fromAddress != null && !fromAddress.isBlank())
                ? fromAddress.trim()
                : "no-reply@talentlink.local";
        this.baseUrl = (baseUrl != null && !baseUrl.isBlank())
                ? baseUrl.trim().replaceAll("/+$", "")
                : "http://localhost:8080";
    }

    /**
     * Gửi bất đồng bộ email chứa mã OTP 6 số đặt lại mật khẩu tới MailHog.
     */
    @Async(AsyncConfig.MAIL_EXECUTOR_BEAN)
    public void sendPasswordResetOtpEmail(
            String toEmail,
            String recipientName,
            String otpCode,
            LocalDateTime expiresAt,
            int expiryMinutes) {
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }
        String subject = "[TalentLink] Mã OTP đặt lại mật khẩu (" + otpCode + ")";
        String htmlContent = renderOtpEmailHtml(toEmail, recipientName, otpCode, expiresAt, expiryMinutes);
        sendHtmlEmail(toEmail.trim(), subject, htmlContent);
    }

    /**
     * Gửi bất đồng bộ email thông báo phỏng vấn (yêu cầu mới, chuyển cho sinh viên, chốt lịch, từ chối, hủy).
     */
    @Async(AsyncConfig.MAIL_EXECUTOR_BEAN)
    public void sendInterviewNotificationEmail(
            String toEmail,
            String recipientName,
            String subject,
            String statusLabel,
            String headline,
            String summaryMessage,
            String companyName,
            String positionTitle,
            String interviewModeCode,
            LocalDateTime interviewTime,
            String noteText,
            String actionPath) {
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }
        String safeSubject = (subject != null && !subject.isBlank())
                ? subject.trim()
                : "[TalentLink] Thông báo lịch phỏng vấn";
        String htmlContent = renderInterviewEmailHtml(
                recipientName,
                safeSubject,
                statusLabel,
                headline,
                summaryMessage,
                companyName,
                positionTitle,
                interviewModeCode,
                interviewTime,
                noteText,
                actionPath);
        sendHtmlEmail(toEmail.trim(), safeSubject, htmlContent);
    }

    public String renderOtpEmailHtml(
            String toEmail,
            String recipientName,
            String otpCode,
            LocalDateTime expiresAt,
            int expiryMinutes) {
        Context context = new Context(Locale.forLanguageTag("vi-VN"));
        context.setVariable("recipientName",
                (recipientName != null && !recipientName.isBlank()) ? recipientName.trim() : toEmail);
        context.setVariable("recipientEmail", toEmail);
        context.setVariable("otpCode", otpCode);
        context.setVariable("expiryMinutes", expiryMinutes);
        context.setVariable("expiresAtText", expiresAt != null ? expiresAt.format(OTP_TIME_FMT) : "");
        context.setVariable("resetUrl", baseUrl + "/reset-password?email=" + toEmail);
        return templateEngine.process(OTP_TEMPLATE, context);
    }

    public String renderInterviewEmailHtml(
            String recipientName,
            String emailTitle,
            String statusLabel,
            String headline,
            String summaryMessage,
            String companyName,
            String positionTitle,
            String interviewModeCode,
            LocalDateTime interviewTime,
            String noteText,
            String actionPath) {
        Context context = new Context(Locale.forLanguageTag("vi-VN"));
        context.setVariable("emailTitle", emailTitle);
        context.setVariable("recipientName",
                (recipientName != null && !recipientName.isBlank()) ? recipientName.trim() : "Bạn");
        context.setVariable("statusLabel",
                (statusLabel != null && !statusLabel.isBlank()) ? statusLabel.trim() : "Cập nhật phỏng vấn");
        context.setVariable("headline",
                (headline != null && !headline.isBlank()) ? headline.trim() : "Thông báo lịch phỏng vấn");
        context.setVariable("summaryMessage",
                (summaryMessage != null && !summaryMessage.isBlank())
                        ? summaryMessage.trim()
                        : "Bạn có cập nhật mới về yêu cầu phỏng vấn trên hệ thống TalentLink.");
        context.setVariable("companyName",
                (companyName != null && !companyName.isBlank()) ? companyName.trim() : "Đối tác tuyển dụng");
        context.setVariable("positionTitle",
                (positionTitle != null && !positionTitle.isBlank()) ? positionTitle.trim() : "Vị trí tuyển dụng");
        context.setVariable("interviewModeLabel", formatInterviewMode(interviewModeCode));
        context.setVariable("interviewTimeText",
                interviewTime != null ? interviewTime.format(INTERVIEW_TIME_FMT) : "");
        context.setVariable("noteText", noteText != null ? noteText.trim() : "");
        String safePath = (actionPath != null && actionPath.startsWith("/")) ? actionPath : "/notifications";
        context.setVariable("actionUrl", baseUrl + safePath);
        return templateEngine.process(INTERVIEW_TEMPLATE, context);
    }

    private void sendHtmlEmail(String toEmail, String subject, String htmlContent) {
        if (!mailEnabled) {
            log.debug("[MAILHOG - DISABLED] Bỏ qua gửi mail tới [{}] (app.mail.enabled=false). Tiêu đề: {}",
                    toEmail, subject);
            return;
        }
        if (mailSender == null) {
            log.warn("[MAILHOG] JavaMailSender chưa được cấu hình, bỏ qua gửi mail tới [{}].", toEmail);
            return;
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("[MAILHOG - SENT] Đã gửi email HTML bất đồng bộ tới [{}] | Tiêu đề: {}", toEmail, subject);
        } catch (MailException | MessagingException ex) {
            log.warn("[MAILHOG - WARN] Không thể gửi email tới [{}] (kiểm tra MailHog SMTP đang chạy): {}",
                    toEmail, ex.getMessage());
        }
    }

    private String formatInterviewMode(String modeCode) {
        if ("OFFLINE".equalsIgnoreCase(modeCode)) {
            return "Trực tiếp (Offline)";
        }
        return "Trực tuyến (Online)";
    }
}
