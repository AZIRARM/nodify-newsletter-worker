package com.nodify.newsletter.services;

import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.repository.CampaignRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.CampaignService;

@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {

    @Mock
    private CampaignRepository campaignRepository;

    @InjectMocks
    private CampaignService campaignService;

    @Test
    void findOrCreateByCode_whenExists_returnsExisting() {
        Campaign existing = new Campaign();
        existing.setCampaignCode("CAMP-1");
        when(campaignRepository.findByCampaignCode("CAMP-1")).thenReturn(Optional.of(existing));

        Campaign result = campaignService.findOrCreateByCode("CAMP-1");

        assertSame(existing, result);
        verify(campaignRepository, never()).save(any());
    }

    @Test
    void findOrCreateByCode_whenNotExists_createsNew() {
        when(campaignRepository.findByCampaignCode("CAMP-2")).thenReturn(Optional.empty());

        Campaign result = campaignService.findOrCreateByCode("CAMP-2");

        assertNotNull(result);
        assertEquals("CAMP-2", result.getCampaignCode());
        assertEquals("CAMP-2", result.getName());
        assertTrue(result.getActive().booleanValue());
    }
}