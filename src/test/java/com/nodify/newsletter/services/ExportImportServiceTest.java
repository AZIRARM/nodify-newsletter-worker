package com.nodify.newsletter.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.repository.NewsletterRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.ExportImportService;

@ExtendWith(MockitoExtension.class)
class ExportImportServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private NewsletterRepository newsletterRepository;

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private UserNewsletterStatusRepository statusRepository;

    @InjectMocks
    private ExportImportService exportImportService;

    @Test
    void exportAll_returnsJsonWithAllEntities() throws Exception {
        User user = new User();
        user.setEmail("test@example.com");
        Newsletter newsletter = new Newsletter();
        newsletter.setTitle("Newsletter");
        Campaign campaign = new Campaign();
        campaign.setName("Campaign");
        UserNewsletterStatus status = new UserNewsletterStatus();

        when(userRepository.findAll()).thenReturn(List.of(user));
        when(newsletterRepository.findAll()).thenReturn(List.of(newsletter));
        when(campaignRepository.findAll()).thenReturn(List.of(campaign));
        when(statusRepository.findAll()).thenReturn(List.of(status));

        byte[] result = exportImportService.exportAll();

        assertNotNull(result);
        String json = new String(result, StandardCharsets.UTF_8);
        assertTrue(json.contains("users"));
        assertTrue(json.contains("newsletters"));
        assertTrue(json.contains("campaigns"));
        assertTrue(json.contains("statuses"));
    }

    @Test
    void importAll_withUsers_importsUsers() throws Exception {
        String json = "{\"users\":[{\"email\":\"test@example.com\"}]}";
        InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));

        exportImportService.importAll(in);

        verify(userRepository, times(1)).saveAll(anyList());
    }

    @Test
    void importAll_withNewsletters_importsNewsletters() throws Exception {
        String json = "{\"newsletters\":[{\"title\":\"Newsletter\"}]}";
        InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));

        exportImportService.importAll(in);

        verify(newsletterRepository, times(1)).saveAll(anyList());
    }

    @Test
    void importAll_withCampaigns_importsCampaigns() throws Exception {
        String json = "{\"campaigns\":[{\"name\":\"Campaign\"}]}";
        InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));

        exportImportService.importAll(in);

        verify(campaignRepository, times(1)).saveAll(anyList());
    }

    @Test
    void importAll_withEmptyJson_doesNothing() throws Exception {
        String json = "{}";
        InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));

        exportImportService.importAll(in);

        verifyNoInteractions(userRepository, newsletterRepository, campaignRepository, statusRepository);
    }
}