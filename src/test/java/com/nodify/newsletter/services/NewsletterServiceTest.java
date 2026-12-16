package com.nodify.newsletter.services;

import com.nodify.newsletter.dto.NodifyContent;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.repository.NewsletterRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.NewsletterService;

@ExtendWith(MockitoExtension.class)
class NewsletterServiceTest {

    @Mock
    private NewsletterRepository newsletterRepository;

    @InjectMocks
    private NewsletterService newsletterService;

    @Test
    void findOrCreateByCode_whenExists_returnsExisting() {
        Newsletter existing = new Newsletter();
        existing.setNewsletterCode("CODE-1");
        when(newsletterRepository.findByNewsletterCode("CODE-1")).thenReturn(Optional.of(existing));

        Newsletter result = newsletterService.findOrCreateByCode("CODE-1");

        assertSame(existing, result);
        verify(newsletterRepository, never()).save(any());
    }

    @Test
    void findOrCreateByCode_whenNotExists_createsNew() {
        when(newsletterRepository.findByNewsletterCode("CODE-2")).thenReturn(Optional.empty());

        Newsletter result = newsletterService.findOrCreateByCode("CODE-2");

        assertNotNull(result);
        assertEquals("CODE-2", result.getNewsletterCode());
        assertNotNull(result.getCreatedAt());
    }

    @Test
    void updateFromNodifyContent_updatesFieldsAndSaves() {
        Newsletter newsletter = new Newsletter();
        NodifyContent content = new NodifyContent();
        content.setTitle("Title");
        content.setSubject("Subject");
        content.setMainHtml("<p>HTML</p>");

        when(newsletterRepository.save(newsletter)).thenReturn(newsletter);

        Newsletter result = newsletterService.updateFromNodifyContent(newsletter, content);

        assertEquals("Title", result.getTitle());
        assertEquals("Subject", result.getSubject());
        assertEquals("<p>HTML</p>", result.getContentHtml());
        assertNotNull(result.getUpdatedAt());
        verify(newsletterRepository, times(1)).save(newsletter);
    }
}