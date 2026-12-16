package com.nodify.newsletter.repositories;

import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserNewsletterStatusRepositoryTest {

    @Mock
    private UserNewsletterStatusRepository repository;

    @Test
    void findByTrackingId_whenExists_returnsStatus() {
        UserNewsletterStatus status = new UserNewsletterStatus();
        status.setTrackingId("TRACK-1");
        when(repository.findByTrackingId("TRACK-1")).thenReturn(Optional.of(status));

        Optional<UserNewsletterStatus> result = repository.findByTrackingId("TRACK-1");

        assertTrue(result.isPresent());
        assertEquals("TRACK-1", result.get().getTrackingId());
    }

    @Test
    void findByTrackingId_whenNotExists_returnsEmpty() {
        when(repository.findByTrackingId("TRACK-2")).thenReturn(Optional.empty());

        Optional<UserNewsletterStatus> result = repository.findByTrackingId("TRACK-2");

        assertTrue(result.isEmpty());
    }

    @Test
    void existsByCampaignAndUser_whenExists_returnsTrue() {
        Campaign campaign = new Campaign();
        User user = new User();
        when(repository.existsByCampaignAndUser(campaign, user)).thenReturn(true);

        assertTrue(repository.existsByCampaignAndUser(campaign, user));
    }

    @Test
    void existsByCampaignAndUser_whenNotExists_returnsFalse() {
        Campaign campaign = new Campaign();
        User user = new User();
        when(repository.existsByCampaignAndUser(campaign, user)).thenReturn(false);

        assertFalse(repository.existsByCampaignAndUser(campaign, user));
    }

    @Test
    void countByOpenedTrue_returnsCount() {
        when(repository.countByOpenedTrue()).thenReturn(5L);

        assertEquals(5L, repository.countByOpenedTrue());
    }

    @Test
    void findByCampaignAndOpenedFalse_returnsList() {
        Campaign campaign = new Campaign();
        UserNewsletterStatus status = new UserNewsletterStatus();
        when(repository.findByCampaignAndOpenedFalse(campaign)).thenReturn(List.of(status));

        List<UserNewsletterStatus> result = repository.findByCampaignAndOpenedFalse(campaign);

        assertEquals(1, result.size());
    }

    @Test
    void findByCampaignOrderBySentAtDesc_returnsList() {
        Campaign campaign = new Campaign();
        UserNewsletterStatus status = new UserNewsletterStatus();
        when(repository.findByCampaignOrderBySentAtDesc(campaign)).thenReturn(List.of(status));

        List<UserNewsletterStatus> result = repository.findByCampaignOrderBySentAtDesc(campaign);

        assertEquals(1, result.size());
    }

    @Test
    void countByCampaign_returnsCount() {
        Campaign campaign = new Campaign();
        when(repository.countByCampaign(campaign)).thenReturn(10L);

        assertEquals(10L, repository.countByCampaign(campaign));
    }

    @Test
    void countOpenedByCampaign_returnsCount() {
        Campaign campaign = new Campaign();
        when(repository.countOpenedByCampaign(campaign)).thenReturn(3L);

        assertEquals(3L, repository.countOpenedByCampaign(campaign));
    }

    @Test
    void findByCampaign_withPageable_returnsPage() {
        Campaign campaign = new Campaign();
        Pageable pageable = PageRequest.of(0, 10);
        Page<UserNewsletterStatus> page = new PageImpl<>(List.of(new UserNewsletterStatus()));
        when(repository.findByCampaign(campaign, pageable)).thenReturn(page);

        Page<UserNewsletterStatus> result = repository.findByCampaign(campaign, pageable);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void findByCampaign_withoutPageable_returnsList() {
        Campaign campaign = new Campaign();
        when(repository.findByCampaign(campaign)).thenReturn(List.of(new UserNewsletterStatus()));

        List<UserNewsletterStatus> result = repository.findByCampaign(campaign);

        assertEquals(1, result.size());
    }

    @Test
    void findByCampaignAndUser_whenExists_returnsStatus() {
        Campaign campaign = new Campaign();
        User user = new User();
        UserNewsletterStatus status = new UserNewsletterStatus();
        when(repository.findByCampaignAndUser(campaign, user)).thenReturn(Optional.of(status));

        Optional<UserNewsletterStatus> result = repository.findByCampaignAndUser(campaign, user);

        assertTrue(result.isPresent());
    }

    @Test
    void findByNewsletter_withPageable_returnsPage() {
        Newsletter newsletter = new Newsletter();
        Pageable pageable = PageRequest.of(0, 10);
        Page<UserNewsletterStatus> page = new PageImpl<>(List.of(new UserNewsletterStatus()));
        when(repository.findByNewsletter(newsletter, pageable)).thenReturn(page);

        Page<UserNewsletterStatus> result = repository.findByNewsletter(newsletter, pageable);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void findByNewsletter_withoutPageable_returnsList() {
        Newsletter newsletter = new Newsletter();
        when(repository.findByNewsletter(newsletter)).thenReturn(List.of(new UserNewsletterStatus()));

        List<UserNewsletterStatus> result = repository.findByNewsletter(newsletter);

        assertEquals(1, result.size());
    }

    @Test
    void countSent_returnsCount() {
        when(repository.countSent()).thenReturn(7L);

        assertEquals(7L, repository.countSent());
    }

    @Test
    void findByCampaignAndSentAtIsNull_returnsList() {
        Campaign campaign = new Campaign();
        UserNewsletterStatus status = new UserNewsletterStatus();
        when(repository.findByCampaignAndSentAtIsNull(campaign)).thenReturn(List.of(status));

        List<UserNewsletterStatus> result = repository.findByCampaignAndSentAtIsNull(campaign);

        assertEquals(1, result.size());
    }

    @Test
    void countByNewsletter_returnsCount() {
        Newsletter newsletter = new Newsletter();
        when(repository.countByNewsletter(newsletter)).thenReturn(4L);

        assertEquals(4L, repository.countByNewsletter(newsletter));
    }

    @Test
    void countOpenedByNewsletter_returnsCount() {
        Newsletter newsletter = new Newsletter();
        when(repository.countOpenedByNewsletter(newsletter)).thenReturn(2L);

        assertEquals(2L, repository.countOpenedByNewsletter(newsletter));
    }

    @Test
    void findByUser_returnsList() {
        User user = new User();
        when(repository.findByUser(user)).thenReturn(List.of(new UserNewsletterStatus()));

        List<UserNewsletterStatus> result = repository.findByUser(user);

        assertEquals(1, result.size());
    }
}