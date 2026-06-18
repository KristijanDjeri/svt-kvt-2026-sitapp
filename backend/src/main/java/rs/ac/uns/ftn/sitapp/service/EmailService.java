package rs.ac.uns.ftn.sitapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.model.entity.User;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${sitapp.mail.from}")
    private String from;

    public void sendRegistrationApproved(User user) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("SitApp - Registration approved");
        message.setText(
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp registration has been approved. You can now log in.\n\n"
                        + "Username: " + user.getUsername());
        mailSender.send(message);
    }

    public void sendPasswordChanged(User user) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("SitApp - Password changed");
        message.setText(
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp password was changed successfully.\n\n"
                        + "If you did not make this change, contact the administrator immediately.");
        mailSender.send(message);
    }

    public void sendRegistrationRejected(User user) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("SitApp - Registration rejected");
        message.setText(
                "Hello " + user.getFirstName() + ",\n\n"
                        + "Your SitApp registration request was rejected by an administrator.\n\n"
                        + "If you believe this is a mistake, please contact support.");
        mailSender.send(message);
    }

}
