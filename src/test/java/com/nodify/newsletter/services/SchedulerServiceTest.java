package com.nodify.newsletter.services;

import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.model.UserNewsletterSubscription;
import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserNewsletterSubscriptionRepository;
import com.nodify.newsletter.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.EmailService;
import com.nodify.newsletter.service.SchedulerService;

@ExtendWith(MockitoExtension.class)
class SchedulerServiceTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private UserNewsletterStatusRepository statusRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserNewsletterSubscriptionRepository subscriptionRepository;

    @InjectMocks
    private SchedulerService schedulerService;

    @Test
    void startCampaign_whenBeforeStartDate_returnsEarly() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setStartDate(LocalDateTime.now().plusDays(1));

        schedulerService.startCampaign(campaign);

        verify(campaignRepository, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void startCampaign_whenAfterEndDate_setsExpired() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setEndDate(LocalDateTime.now().minusDays(1));

        schedulerService.startCampaign(campaign);

        assertEquals("EXPIRED", campaign.getStatus());
        verify(campaignRepository, times(1)).save(campaign);
        verifyNoInteractions(emailService);
    }

    @Test
    void startCampaign_whenValid_sendsToSubscribers() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        Newsletter newsletter = new Newsletter();
        campaign.setNewsletter(newsletter);

        User user = new User();
        user.setEmail("test@example.com");

        UserNewsletterSubscription subscription = new UserNewsletterSubscription();
        subscription.setUser(user);
        subscription.setNewsletter(newsletter);

        when(subscriptionRepository.findByNewsletter(newsletter)).thenReturn(List.of(subscription));
        when(statusRepository.findByCampaignAndUser(campaign, user)).thenReturn(Optional.empty());

        schedulerService.startCampaign(campaign);

        verify(statusRepository, times(1)).save(any(UserNewsletterStatus.class));
        verify(emailService, times(1)).sendNewsletter(user, newsletter);
        assertEquals("COMPLETED", campaign.getStatus());
    }

    @Test
    void startCampaign_whenAlreadySent_doesNotResend() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        Newsletter newsletter = new Newsletter();
        campaign.setNewsletter(newsletter);

        User user = new User();
        user.setEmail("test@example.com");

        UserNewsletterSubscription subscription = new UserNewsletterSubscription();
        subscription.setUser(user);
        subscription.setNewsletter(newsletter);

        UserNewsletterStatus existing = new UserNewsletterStatus();
        existing.setSentAt(LocalDateTime.now());

        when(subscriptionRepository.findByNewsletter(newsletter)).thenReturn(List.of(subscription));
        when(statusRepository.findByCampaignAndUser(campaign, user)).thenReturn(Optional.of(existing));

        schedulerService.startCampaign(campaign);

        verify(statusRepository, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void retryCampaign_whenAfterEndDate_deactivates() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setEndDate(LocalDateTime.now().minusDays(1));

        schedulerService.retryCampaign(campaign);

        assertFalse(campaign.getActive().booleanValue());
        verify(campaignRepository, times(1)).save(campaign);
    }

    @Test
    void retryCampaign_whenNotSent_resends() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        Newsletter newsletter = new Newsletter();
        campaign.setNewsletter(newsletter);

        User user = new User();
        UserNewsletterStatus status = new UserNewsletterStatus();
        status.setUser(user);
        status.setCampaign(campaign);

        when(statusRepository.findByCampaignAndSentAtIsNull(campaign)).thenReturn(List.of(status));

        schedulerService.retryCampaign(campaign);

        assertNotNull(status.getSentAt());
        assertNotNull(status.getTrackingId());
        verify(statusRepository, times(1)).save(status);
        verify(emailService, times(1)).sendNewsletter(user, newsletter);
    }

    @Test
    void checkScheduledCampaigns_startsScheduledCampaigns() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setStatus("SCHEDULED");
        campaign.setStartDate(LocalDateTime.now().minusMinutes(1));

        when(campaignRepository.findByScheduledStartBeforeAndStatus(any(), eq("SCHEDULED")))
                .thenReturn(List.of(campaign));
        when(campaignRepository.findByRetryDateTimeBeforeAndActiveTrue(any())).thenReturn(List.of());

        schedulerService.checkScheduledCampaigns();

        verify(subscriptionRepository, times(1)).findByNewsletter(any());
    }

    @Test
    void checkScheduledCampaigns_expiresCampaignPastEndDate() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setStatus("SCHEDULED");
        campaign.setEndDate(LocalDateTime.now().minusDays(1));

        when(campaignRepository.findByScheduledStartBeforeAndStatus(any(), eq("SCHEDULED")))
                .thenReturn(List.of(campaign));
        when(campaignRepository.findByRetryDateTimeBeforeAndActiveTrue(any())).thenReturn(List.of());

        schedulerService.checkScheduledCampaigns();

        assertEquals("EXPIRED", campaign.getStatus());
        verify(campaignRepository, times(1)).save(campaign);
    }

    @Test
    void checkScheduledCampaigns_retriesActiveCampaigns() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setActive(true);
        campaign.setRetryIntervalMinutes(30);
        Newsletter newsletter = new Newsletter();
        campaign.setNewsletter(newsletter);

        when(campaignRepository.findByScheduledStartBeforeAndStatus(any(), eq("SCHEDULED")))
                .thenReturn(List.of());
        when(campaignRepository.findByRetryDateTimeBeforeAndActiveTrue(any()))
                .thenReturn(List.of(campaign));
        when(statusRepository.findByCampaignAndSentAtIsNull(campaign)).thenReturn(List.of());

        schedulerService.checkScheduledCampaigns();

        assertNotNull(campaign.getRetryDateTime());
        verify(campaignRepository, atLeastOnce()).save(campaign);
    }
}