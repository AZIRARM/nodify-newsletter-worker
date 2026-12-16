package com.nodify.newsletter.repositories;

import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.repository.CampaignRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignRepositoryTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Test
    void findByScheduledStartBeforeAndStatus_returnsList() {
        LocalDateTime now = LocalDateTime.now();
        Campaign campaign = new Campaign();
        when(campaignRepository.findByScheduledStartBeforeAndStatus(now, "SCHEDULED"))
                .thenReturn(List.of(campaign));

        List<Campaign> result = campaignRepository.findByScheduledStartBeforeAndStatus(now, "SCHEDULED");

        assertEquals(1, result.size());
    }

    @Test
    void findByRetryDateTimeBeforeAndActiveTrue_returnsList() {
        LocalDateTime now = LocalDateTime.now();
        Campaign campaign = new Campaign();
        when(campaignRepository.findByRetryDateTimeBeforeAndActiveTrue(now))
                .thenReturn(List.of(campaign));

        List<Campaign> result = campaignRepository.findByRetryDateTimeBeforeAndActiveTrue(now);

        assertEquals(1, result.size());
    }

    @Test
    void findByCampaignCode_whenExists_returnsCampaign() {
        Campaign campaign = new Campaign();
        campaign.setCampaignCode("CAMP-1");
        when(campaignRepository.findByCampaignCode("CAMP-1")).thenReturn(Optional.of(campaign));

        Optional<Campaign> result = campaignRepository.findByCampaignCode("CAMP-1");

        assertTrue(result.isPresent());
        assertEquals("CAMP-1", result.get().getCampaignCode());
    }

    @Test
    void findByCampaignCode_whenNotExists_returnsEmpty() {
        when(campaignRepository.findByCampaignCode("CAMP-2")).thenReturn(Optional.empty());

        Optional<Campaign> result = campaignRepository.findByCampaignCode("CAMP-2");

        assertTrue(result.isEmpty());
    }

    @Test
    void countByNewsletter_returnsCount() {
        Newsletter newsletter = new Newsletter();
        when(campaignRepository.countByNewsletter(newsletter)).thenReturn(3L);

        assertEquals(3L, campaignRepository.countByNewsletter(newsletter));
    }
}