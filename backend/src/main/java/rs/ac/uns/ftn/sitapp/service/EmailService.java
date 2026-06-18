package rs.ac.uns.ftn.sitapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import rs.ac.uns.ftn.sitapp.model.entity.User;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${sitapp.mail.from}")
    private String from;

    @Value("${sitapp.mail.enabled:true}")
    private boolean mailEnabled;

    public void sendRegistrationApproved(User user) {
        sendOrLog(user.getEmail(), "SitApp - Registration approved",
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp registration has been approved. You can now log in.\n\n"
                        + "Username: " + user.getUsername());
    }

    public void sendPasswordChanged(User user) {
        sendOrLog(user.getEmail(), "SitApp - Password changed",
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp password was changed successfully.\n\n"
                        + "If you did not make this change, contact the administrator immediately.");
    }

    public void sendRegistrationRejected(User user) {
        sendOrLog(user.getEmail(), "SitApp - Registration rejected",
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp registration request was rejected by an administrator.\n\n"
                        + "If you believe this is a mistake, please contact support.");
    }

    private void sendOrLog(String to, String subject, String text) {
        if (!mailEnabled) {
            log.info("Email disabled (dev mode). To: {}, Subject: {}, Body:\n{}", to, subject, text);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

}
