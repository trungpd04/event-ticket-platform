package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.lock.DatabaseJobLock;
import com.trungpd.eventticketprocess.domain.Event;
import com.trungpd.eventticketprocess.domain.EventStatus;
import com.trungpd.eventticketprocess.domain.Role;
import com.trungpd.eventticketprocess.domain.UserStatus;
import com.trungpd.eventticketprocess.repository.EventRepository;
import com.trungpd.eventticketprocess.repository.UserRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class PendingEventReminderJob {

    private static final Logger log = LoggerFactory.getLogger(PendingEventReminderJob.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final DatabaseJobLock jobLock;
    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String fromEmail;

    public PendingEventReminderJob(
            EventRepository eventRepository,
            UserRepository userRepository,
            DatabaseJobLock jobLock,
            JavaMailSender mailSender,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:}") String fromEmail) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.jobLock = jobLock;
        this.mailSender = mailSender;
        this.mailEnabled = mailEnabled;
        this.fromEmail = fromEmail;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "${app.scheduler.time-zone:Asia/Ho_Chi_Minh}")
    public void sendReminders() {
        if (!mailEnabled) {
            return;
        }
        jobLock.execute(1_005L, () -> {
            List<Event> events = eventRepository.findByStatusAndTicketSaleStartTimeAfterOrderByTicketSaleStartTime(
                    EventStatus.PENDING_REVIEW, LocalDateTime.now());
            if (events.isEmpty()) {
                return 0;
            }
            List<String> recipients = userRepository.findByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)
                    .stream().map(user -> user.getEmail()).toList();
            String content = buildContent(events);
            recipients.forEach(email -> send(email, content));
            log.info("Sent reminder for {} pending event(s) to {} admin(s)", events.size(), recipients.size());
            return recipients.size();
        }, 0);
    }

    private void send(String recipient, String content) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(recipient);
            helper.setSubject("Nhắc việc: sự kiện chưa được duyệt trước thời gian mở bán");
            helper.setText(content, true);
            mailSender.send(message);
        } catch (Exception exception) {
            log.error("Failed to send pending event reminder to {}", recipient, exception);
        }
    }

    private String buildContent(List<Event> events) {
        StringBuilder content = new StringBuilder("<p>Các sự kiện sau chưa được duyệt và sắp đến thời gian mở bán:</p><ul>");
        events.forEach(event -> content.append("<li><strong>")
                .append(escapeHtml(event.getTitle()))
                .append("</strong> - mở bán lúc ")
                .append(event.getTicketSaleStartTime().format(FORMATTER))
                .append("</li>"));
        return content.append("</ul><p>Vui lòng kiểm tra và xử lý trên trang quản trị.</p>").toString();
    }

    private String escapeHtml(String value) {
        return value == null ? "" : value.replace("&", "&amp;")
                .replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
