package com.nodify.newsletter.controllers;

import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.repository.NewsletterRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserRepository;
import com.nodify.newsletter.service.SchedulerService;
import com.nodify.newsletter.controller.CampaignController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignControllerTest {

    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserNewsletterStatusRepository statusRepository;
    @Mock
    private SchedulerService schedulerService;
    @Mock
    private NewsletterRepository newsletterRepository;
    @Mock
    private Model model;

    @InjectMocks
    private CampaignController controller;

    @Test
    void campaignsPage_returnsView() {
        assertEquals("campaigns", controller.campaignsPage(model));
    }

    @Test
    void campaignDetail_addsCampaignToModel() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        String view = controller.campaignDetail(1L, model);

        assertEquals("campaign-detail", view);
        verify(model).addAttribute("campaign", campaign);
    }

    @Test
    void scheduleForm_addsCampaignToModel() {
        Campaign campaign = new Campaign();
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        String view = controller.scheduleForm(1L, model);

        assertEquals("schedule-form", view);
        verify(model).addAttribute("campaign", campaign);
    }

    @Test
    void getCampaigns_returnsListWithStats() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Camp");
        campaign.setStatus("SENDING");
        Newsletter newsletter = new Newsletter();
        newsletter.setId(10L);
        newsletter.setTitle("Title");
        campaign.setNewsletter(newsletter);

        UserNewsletterStatus sent = new UserNewsletterStatus();
        sent.setSentAt(LocalDateTime.now());
        sent.setOpened(true);
        UserNewsletterStatus notSent = new UserNewsletterStatus();

        when(campaignRepository.findAll()).thenReturn(List.of(campaign));
        when(statusRepository.findByCampaign(eq(campaign), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sent, notSent)));

        List<Map<String, Object>> result = controller.getCampaigns();

        assertEquals(1, result.size());
        Map<String, Object> map = result.get(0);
        assertEquals(1L, map.get("id"));
        assertEquals("Camp", map.get("name"));
        assertEquals(1L, map.get("sentCount"));
        assertEquals(1L, map.get("openedCount"));
        assertEquals(100L, map.get("openRate"));
        assertEquals(10L, map.get("newsletterId"));
    }

    @Test
    void getCampaign_whenExists_returnsMap() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Camp");
        campaign.setStatus("SENDING");
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        Map<String, Object> result = controller.getCampaign(1L);

        assertEquals(1L, result.get("id"));
        assertEquals("Camp", result.get("name"));
    }

    @Test
    void getCampaign_whenNotFound_returnsEmptyMap() {
        when(campaignRepository.findById(1L)).thenReturn(Optional.empty());

        Map<String, Object> result = controller.getCampaign(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getCampaignStats_whenCampaignExists_returnsCounts() {
        Campaign campaign = new Campaign();
        UserNewsletterStatus sent = new UserNewsletterStatus();
        sent.setSentAt(LocalDateTime.now());
        UserNewsletterStatus opened = new UserNewsletterStatus();
        opened.setSentAt(LocalDateTime.now());
        opened.setOpened(true);

        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(statusRepository.findByCampaign(eq(campaign), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sent, opened)));

        Map<String, Object> result = controller.getCampaignStats(1L);

        assertEquals(2L, result.get("sentCount"));
        assertEquals(1L, result.get("openedCount"));
    }

    @Test
    void getCampaignStats_whenNotFound_returnsZeros() {
        when(campaignRepository.findById(1L)).thenReturn(Optional.empty());

        Map<String, Object> result = controller.getCampaignStats(1L);

        assertEquals(0, result.get("sentCount"));
        assertEquals(0, result.get("openedCount"));
    }

    @Test
    void getCampaignUsers_returnsPagedUsers() {
        Campaign campaign = new Campaign();
        com.nodify.newsletter.model.User user = new com.nodify.newsletter.model.User();
        user.setId(5L);
        user.setEmail("a@b.com");
        UserNewsletterStatus status = new UserNewsletterStatus();
        status.setUser(user);

        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(statusRepository.findByCampaign(eq(campaign), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(status), PageRequest.of(0, 20), 1));

        Map<String, Object> result = controller.getCampaignUsers(1L, 1, 20);

        assertEquals(1L, result.get("total"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> users = (List<Map<String, Object>>) result.get("users");
        assertEquals(1, users.size());
        assertEquals("a@b.com", users.get(0).get("email"));
    }

    @Test
    void createCampaign_savesCampaign() {
        Newsletter newsletter = new Newsletter();
        newsletter.setId(10L);
        when(newsletterRepository.findById(10L)).thenReturn(Optional.of(newsletter));

        Map<String, Object> data = Map.of(
                "name", "Camp",
                "newsletterId", "10",
                "startDate", "2026-01-01T10:00:00",
                "endDate", "2026-12-31T10:00:00",
                "scheduledStart", "2026-01-01T09:00:00"
        );

        controller.createCampaign(data);

        verify(campaignRepository, times(1)).save(any(Campaign.class));
    }

    @Test
    void createCampaign_withoutScheduledStart_setsSending() {
        Newsletter newsletter = new Newsletter();
        when(newsletterRepository.findById(10L)).thenReturn(Optional.of(newsletter));

        Map<String, Object> data = Map.of(
                "name", "Camp",
                "newsletterId", "10"
        );

        controller.createCampaign(data);

        verify(campaignRepository, times(1)).save(argThat(c -> "SENDING".equals(c.getStatus())));
    }

    @Test
    void deleteCampaign_whenExists_deletesStatusesAndCampaign() {
        Campaign campaign = new Campaign();
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(statusRepository.findByCampaign(eq(campaign), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        ResponseEntity<?> response = controller.deleteCampaign(1L);

        assertEquals(200, response.getStatusCode().value());
        verify(statusRepository, times(1)).deleteAll(anyList());
        verify(campaignRepository, times(1)).delete(campaign);
    }

    @Test
    void deleteCampaign_whenNotFound_returns404() {
        when(campaignRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.deleteCampaign(1L);

        assertEquals(404, response.getStatusCode().value());
    }

    @Test
    void updateSchedule_updatesFieldsAndRedirects() {
        Campaign campaign = new Campaign();
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        String view = controller.updateSchedule(1L,
                "2026-01-01T10:00:00",
                "2026-01-01T09:00:00",
                "2026-12-31T10:00:00",
                30,
                true);

        assertEquals("redirect:/api/campaigns/1/detail", view);
        assertEquals("SCHEDULED", campaign.getStatus());
        assertEquals(30, campaign.getRetryIntervalMinutes());
        assertTrue(campaign.getActive());
        verify(campaignRepository, times(1)).save(campaign);
    }

    @Test
    void retryCampaign_whenExists_delegatesToScheduler() {
        Campaign campaign = new Campaign();
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        ResponseEntity<?> response = controller.retryCampaign(1L);

        assertEquals(200, response.getStatusCode().value());
        verify(schedulerService, times(1)).retryCampaign(campaign);
    }

    @Test
    void retryCampaign_whenNotFound_returns404() {
        when(campaignRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.retryCampaign(1L);

        assertEquals(404, response.getStatusCode().value());
    }
}