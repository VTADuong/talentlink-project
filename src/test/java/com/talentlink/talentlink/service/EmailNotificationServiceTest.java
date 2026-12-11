package com.talentlink.talentlink.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.talentlink.talentlink.config.AsyncConfig;
import com.talentlink.talentlink.entity.InterviewRequest;
import com.talentlink.talentlink.entity.InterviewStatus;
import com.talentlink.talentlink.entity.Profile;
import com.talentlink.talentlink.entity.User;
import com.talentlink.talentlink.repository.InterviewRequestRepository;
import com.talentlink.talentlink.repository.PasswordResetOtpRepository;
import com.talentlink.talentlink.repository.ProfileRepository;
import com.talentlink.talentlink.repository.UserRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Unit test cho luồng gửi email thật qua Spring Mail / MailHog với Thymeleaf & @Async (Task T4E7AC0):
 * - Render template Thymeleaf thật (templates/email/otp-reset-password.html & interview-notification.html).
 * - Kiểm tra cấu hình @EnableAsync + @Async("mailTaskExecutor").
 * - Kiểm tra tích hợp gọi gửi mail bất đồng bộ từ PasswordService và InterviewWorkflowService.
 */
@ExtendWith(MockitoExtension.class)
class EmailNotificationServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private SpringTemplateEngine templateEngine;
    private EmailNotificationService emailService;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);

        emailService = new EmailNotificationService(
                mailSender,
                templateEngine,
                true,
                "no-reply@talentlink.local",
                "http://localhost:8080");
    }

    @Test
    @DisplayName("T4E7AC0-1: Gửi email OTP quên mật khẩu bằng Thymeleaf & Spring Mail (UTF-8 HTML) với @Async")
    void sendPasswordResetOtpEmail_RendersThymeleafAndSendsViaSpringMail() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        LocalDateTime expiresAt = LocalDateTime.of(2026, 12, 15, 10, 30, 0);
        String html = emailService.renderOtpEmailHtml(
                "student01@talentlink.demo", "Nguyễn Văn An", "482915", expiresAt, 10);

        assertTrue(html.contains("Nguyễn Văn An"));
        assertTrue(html.contains("482915"));
        assertTrue(html.contains("15/12/2026 10:30:00"));
        assertTrue(html.contains("/reset-password?email=student01@talentlink.demo"));

        emailService.sendPasswordResetOtpEmail(
                "student01@talentlink.demo", "Nguyễn Văn An", "482915", expiresAt, 10);

        verify(mailSender).send(mimeMessage);
        assertEquals("[TalentLink] Mã OTP đặt lại mật khẩu (482915)", mimeMessage.getSubject());
        assertEquals("student01@talentlink.demo", mimeMessage.getAllRecipients()[0].toString());

        Method method = EmailNotificationService.class.getMethod(
                "sendPasswordResetOtpEmail", String.class, String.class, String.class, LocalDateTime.class, int.class);
        Async asyncAnnotation = method.getAnnotation(Async.class);
        assertNotNull(asyncAnnotation, "sendPasswordResetOtpEmail phải gắn @Async");
        assertEquals(AsyncConfig.MAIL_EXECUTOR_BEAN, asyncAnnotation.value());
    }

    @Test
    @DisplayName("T4E7AC0-2: Gửi email thông báo phỏng vấn bằng Thymeleaf & Spring Mail với @Async")
    void sendInterviewNotificationEmail_RendersThymeleafAndSendsViaSpringMail() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        LocalDateTime interviewTime = LocalDateTime.of(2026, 12, 20, 9, 30);
        String html = emailService.renderInterviewEmailHtml(
                "Trần Thị Bình",
                "[TalentLink] Lời mời phỏng vấn mới từ FPT Software",
                "Đã chuyển cho sinh viên",
                "Bạn nhận được lời mời phỏng vấn mới",
                "Quản trị viên đã chuyển lời mời phỏng vấn vị trí Java Backend Intern.",
                "FPT Software",
                "Java Backend Intern",
                "ONLINE",
                interviewTime,
                "Phỏng vấn qua Google Meet 45 phút.",
                "/me/interviews?status=FORWARDED");

        assertTrue(html.contains("Trần Thị Bình"));
        assertTrue(html.contains("FPT Software"));
        assertTrue(html.contains("Java Backend Intern"));
        assertTrue(html.contains("Trực tuyến (Online)"));
        assertTrue(html.contains("20/12/2026 09:30"));
        assertTrue(html.contains("Phỏng vấn qua Google Meet 45 phút."));
        assertTrue(html.contains("http://localhost:8080/me/interviews?status=FORWARDED"));

        emailService.sendInterviewNotificationEmail(
                "student02@talentlink.demo",
                "Trần Thị Bình",
                "[TalentLink] Lời mời phỏng vấn mới từ FPT Software",
                "Đã chuyển cho sinh viên",
                "Bạn nhận được lời mời phỏng vấn mới",
                "Quản trị viên đã chuyển lời mời phỏng vấn.",
                "FPT Software",
                "Java Backend Intern",
                "ONLINE",
                interviewTime,
                "Phỏng vấn qua Google Meet 45 phút.",
                "/me/interviews?status=FORWARDED");

        verify(mailSender).send(mimeMessage);
        assertEquals("[TalentLink] Lời mời phỏng vấn mới từ FPT Software", mimeMessage.getSubject());

        Method method = EmailNotificationService.class.getMethod(
                "sendInterviewNotificationEmail",
                String.class, String.class, String.class, String.class, String.class,
                String.class, String.class, String.class, String.class, LocalDateTime.class,
                String.class, String.class);
        Async asyncAnnotation = method.getAnnotation(Async.class);
        assertNotNull(asyncAnnotation, "sendInterviewNotificationEmail phải gắn @Async");
        assertEquals(AsyncConfig.MAIL_EXECUTOR_BEAN, asyncAnnotation.value());
    }

    @Test
    @DisplayName("T4E7AC0-3: AsyncConfig bật @EnableAsync và cấu hình ThreadPoolTaskExecutor riêng cho gửi mail")
    void asyncConfigEnablesAsyncAndCreatesMailExecutor() {
        assertNotNull(AsyncConfig.class.getAnnotation(EnableAsync.class), "AsyncConfig phải gắn @EnableAsync");

        AsyncConfig config = new AsyncConfig();
        Executor executor = config.mailTaskExecutor();
        assertTrue(executor instanceof ThreadPoolTaskExecutor);
        ThreadPoolTaskExecutor pool = (ThreadPoolTaskExecutor) executor;
        assertEquals("talentlink-mail-", pool.getThreadNamePrefix());
        pool.shutdown();
    }

    @Test
    @DisplayName("T4E7AC0-4: PasswordService.generateAndLogOtp gọi gửi email OTP bất đồng bộ và không crash khi MailHog tắt")
    void passwordServiceTriggersAsyncOtpEmailAndHandlesSmtpFailureGracefully() {
        UserRepository userRepo = mock(UserRepository.class);
        PasswordResetOtpRepository otpRepo = mock(PasswordResetOtpRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        EmailNotificationService mockEmailService = mock(EmailNotificationService.class);

        User student = new User();
        student.setId(10L);
        student.setEmail("student01@talentlink.demo");
        student.setFullName("Sinh Viên 01");
        when(userRepo.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(otpRepo.findByEmailIgnoreCaseAndUsedFalseAndInvalidatedFalse("student01@talentlink.demo"))
                .thenReturn(List.of());

        PasswordService passwordService = new PasswordService(userRepo, otpRepo, encoder, mockEmailService);
        Optional<String> error = passwordService.generateAndLogOtp("student01@talentlink.demo");

        assertTrue(error.isEmpty());
        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockEmailService).sendPasswordResetOtpEmail(
                eq("student01@talentlink.demo"),
                eq("Sinh Viên 01"),
                otpCaptor.capture(),
                any(LocalDateTime.class),
                eq(10));
        assertTrue(otpCaptor.getValue().matches("\\d{6}"), "Mã OTP gửi qua email phải gồm 6 chữ số");

        // Kiểm tra khi MailHog chưa bật (MailSendException), EmailNotificationService xử lý an toàn không ném exception
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("Connection refused: localhost:1025"))
                .when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> emailService.sendPasswordResetOtpEmail(
                "student01@talentlink.demo", "Sinh Viên 01", "123456", LocalDateTime.now().plusMinutes(10), 10));
    }

    @Test
    @DisplayName("T4E7AC0-5: InterviewWorkflowService gửi email thông báo phỏng vấn khi chuyển tiếp và khi sinh viên chốt lịch")
    void interviewWorkflowTriggersAsyncInterviewEmails() {
        InterviewRequestRepository reqRepo = mock(InterviewRequestRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        ProfileRepository profileRepo = mock(ProfileRepository.class);
        AvatarService avatarService = mock(AvatarService.class);
        EmailNotificationService mockEmailService = mock(EmailNotificationService.class);

        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@talentlink.demo");
        admin.setFullName("Quản Trị Viên");

        User student = new User();
        student.setId(2L);
        student.setEmail("student01@talentlink.demo");
        student.setFullName("Nguyễn Văn An");

        User partner = new User();
        partner.setId(3L);
        partner.setEmail("partner1@talentlink.demo");
        partner.setFullName("HR Công ty ABC");

        Profile profile = new Profile();
        profile.setId(20L);
        profile.setUserId(2L);

        InterviewRequest req = new InterviewRequest();
        req.setId(100L);
        req.setPartnerUserId(3L);
        req.setProfileId(20L);
        req.setCompanyName("Công ty ABC");
        req.setPositionTitle("Java Intern");
        req.setInterviewMode("ONLINE");
        req.setProposedTime(LocalDateTime.now().plusDays(3));
        req.setStatus(InterviewStatus.PENDING.name());

        when(userRepo.findByEmailIgnoreCase("admin@talentlink.demo")).thenReturn(Optional.of(admin));
        when(userRepo.findByEmailIgnoreCase("student01@talentlink.demo")).thenReturn(Optional.of(student));
        when(userRepo.findById(2L)).thenReturn(Optional.of(student));
        when(userRepo.findById(3L)).thenReturn(Optional.of(partner));
        when(profileRepo.findById(20L)).thenReturn(Optional.of(profile));
        when(profileRepo.findByUserId(2L)).thenReturn(Optional.of(profile));
        when(reqRepo.findById(100L)).thenReturn(Optional.of(req));
        when(reqRepo.save(any(InterviewRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewWorkflowService workflowService = new InterviewWorkflowService(
                reqRepo, userRepo, profileRepo, avatarService, null, mockEmailService);

        workflowService.forwardToStudent("admin@talentlink.demo", 100L, "Chuẩn bị CV đầy đủ");
        verify(mockEmailService).sendInterviewNotificationEmail(
                eq("student01@talentlink.demo"),
                eq("Nguyễn Văn An"),
                contains("Lời mời phỏng vấn"),
                eq("Đã chuyển cho sinh viên"),
                anyString(), anyString(),
                eq("Công ty ABC"), eq("Java Intern"), eq("ONLINE"),
                any(LocalDateTime.class), anyString(), eq("/me/interviews?status=FORWARDED"));

        workflowService.acceptByStudent("student01@talentlink.demo", 100L, "Em sẵn sàng tham gia đúng giờ");
        verify(mockEmailService).sendInterviewNotificationEmail(
                eq("partner1@talentlink.demo"),
                eq("HR Công ty ABC"),
                contains("chấp nhận"),
                eq("Đã chấp nhận (Chốt lịch hẹn)"),
                anyString(), anyString(),
                eq("Công ty ABC"), eq("Java Intern"), eq("ONLINE"),
                any(LocalDateTime.class), eq("Em sẵn sàng tham gia đúng giờ"),
                eq("/partner/interviews?status=ACCEPTED"));
    }
}
