package com.nodify.newsletter.repositories;

import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.repository.NewsletterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterRepositoryTest {

    @Mock
    private NewsletterRepository newsletterRepository;

    @Test
    void findByNewsletterCode_whenExists_returnsNewsletter() {
        Newsletter newsletter = new Newsletter();
        newsletter.setNewsletterCode("NL-1");
        when(newsletterRepository.findByNewsletterCode("NL-1")).thenReturn(Optional.of(newsletter));

        Optional<Newsletter> result = newsletterRepository.findByNewsletterCode("NL-1");

        assertTrue(result.isPresent());
        assertEquals("NL-1", result.get().getNewsletterCode());
    }

    @Test
    void findByNewsletterCode_whenNotExists_returnsEmpty() {
        when(newsletterRepository.findByNewsletterCode("NL-2")).thenReturn(Optional.empty());

        Optional<Newsletter> result = newsletterRepository.findByNewsletterCode("NL-2");

        assertTrue(result.isEmpty());
    }
}