package com.nodify.newsletter.services;

import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;

import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.EmailService;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private EmailService emailService;

    @Test
    void sendNewsletter_whenMailSenderNull_doesNotSend() {
        ReflectionTestUtils.setField(emailService, "mailSender", null);
        User user = new User();
        user.setEmail("test@example.com");
        Newsletter newsletter = new Newsletter();
        newsletter.setSubject("Subject");
        newsletter.setContentHtml("<p>Hello</p>");

        emailService.sendNewsletter(user, newsletter);

        verifyNoInteractions(mailSender);
    }

    @Test
    void sendNewsletter_whenMailSenderPresent_sendsEmail() throws Exception {
        ReflectionTestUtils.setField(emailService, "trackingBaseUrl", "http://localhost:8080");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        User user = new User();
        user.setEmail("test@example.com");
        Newsletter newsletter = new Newsletter();
        newsletter.setSubject("Subject");
        newsletter.setContentHtml("<p>Hello</p>");

        emailService.sendNewsletter(user, newsletter);

        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendNewsletter_whenExceptionThrown_doesNotPropagate() throws Exception {
        ReflectionTestUtils.setField(emailService, "trackingBaseUrl", "http://localhost:8080");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("SMTP error")).when(mailSender).send(any(MimeMessage.class));

        User user = new User();
        user.setEmail("test@example.com");
        Newsletter newsletter = new Newsletter();
        newsletter.setSubject("Subject");
        newsletter.setContentHtml("<p>Hello</p>");

        emailService.sendNewsletter(user, newsletter);

        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}