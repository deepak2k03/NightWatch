package com.nightwatch.notification;

import com.nightwatch.config.NightWatchProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EmailNotificationProvider implements NotificationProvider {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final NightWatchProperties properties;

    public EmailNotificationProvider(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            NightWatchProperties properties
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.properties = properties;
    }

    @Override
    public String channelName() {
        return "smtp";
    }

    @Override
    public boolean isConfigured() {
        String host = properties.getNotifications().getSmtpHost();
        return host != null && !host.isBlank() && mailSenderProvider.getIfAvailable() != null;
    }

    @Override
    public DeliveryResult send(NotificationMessage message) {
        if (!isConfigured()) {
            return new DeliveryResult(false, true, "FAILED", null, "SMTP host or JavaMailSender not configured");
        }
        if (message.recipientEmail() == null || message.recipientEmail().isBlank()) {
            return new DeliveryResult(false, true, "FAILED", null, "No recipient email address available");
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return new DeliveryResult(false, true, "FAILED", null, "JavaMailSender unavailable");
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(properties.getNotifications().getSmtpFromAddress());
            mail.setTo(message.recipientEmail());
            mail.setSubject("[NightWatch][" + message.severity() + "] " + message.incidentId() + " - " + message.resourceId());
            mail.setText(NotificationFormatter.formatPlainText(message));
            sender.send(mail);
            return new DeliveryResult(true, true, "DELIVERED", "smtp-" + UUID.randomUUID().toString().substring(0, 8), null);
        } catch (Exception ex) {
            return new DeliveryResult(false, true, "FAILED", null, ex.getMessage());
        }
    }
}
