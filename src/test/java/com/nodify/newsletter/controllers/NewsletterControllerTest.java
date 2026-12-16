package com.nodify.newsletter.controllers;

import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.model.UserNewsletterSubscription;
import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.controller.NewsletterController;
import com.nodify.newsletter.repository.NewsletterRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserNewsletterSubscriptionRepository;
import com.nodify.newsletter.repository.UserRepository;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterControllerTest {

    @Mock
    private NewsletterRepository newsletterRepository;
    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserNewsletterStatusRepository statusRepository;
    @Mock
    private UserNewsletterSubscriptionRepository subscriptionRepository;
    @Mock
    private Model model;

    @InjectMocks
    private NewsletterController controller;

    @Test
    void newslettersPage_returnsView() {
        assertEquals("newsletters", controller.newslettersPage(model));
    }

    @Test
    void newsletterUsersPage_addsNewsletterToModel() {
        Newsletter newsletter = new Newsletter();
        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));

        String view = controller.newsletterUsersPage(1L, model);

        assertEquals("newsletter-users", view);
        verify(model).addAttribute("newsletter", newsletter);
    }

    @Test
    void getNewsletters_returnsListWithCampaignCount() {
        Newsletter newsletter = new Newsletter();
        newsletter.setId(1L);
        newsletter.setNewsletterCode("NL-1");
        newsletter.setTitle("Title");
        when(newsletterRepository.findAll()).thenReturn(List.of(newsletter));
        when(campaignRepository.countByNewsletter(newsletter)).thenReturn(0L);

        List<Map<String, Object>> result = controller.getNewsletters();

        assertEquals(1, result.size());
        assertEquals("NL-1", result.get(0).get("code"));
        assertEquals(0L, result.get(0).get("campaignCount"));
        assertEquals(true, result.get(0).get("canDelete"));
    }

    @Test
    void createNewsletter_whenValid_savesAndReturnsOk() {
        when(newsletterRepository.findByNewsletterCode("NL-1")).thenReturn(Optional.empty());
        Newsletter saved = new Newsletter();
        saved.setId(1L);
        saved.setNewsletterCode("NL-1");
        saved.setTitle("Title");
        when(newsletterRepository.save(any(Newsletter.class))).thenReturn(saved);

        Map<String, String> body = Map.of(
                "code", "NL-1",
                "title", "Title",
                "subject", "Subject",
                "contentHtml", "<p>Hi</p>"
        );

        ResponseEntity<?> response = controller.createNewsletter(body);

        assertEquals(200, response.getStatusCode().value());
        verify(newsletterRepository, times(1)).save(any(Newsletter.class));
    }

    @Test
    void createNewsletter_whenCodeMissing_returnsBadRequest() {
        Map<String, String> body = Map.of("title", "Title");

        ResponseEntity<?> response = controller.createNewsletter(body);

        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void createNewsletter_whenCodeExists_returnsBadRequest() {
        when(newsletterRepository.findByNewsletterCode("NL-1")).thenReturn(Optional.of(new Newsletter()));

        Map<String, String> body = Map.of("code", "NL-1", "title", "Title");

        ResponseEntity<?> response = controller.createNewsletter(body);

        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void deleteNewsletter_whenUsedByCampaign_returnsError() {
        Newsletter newsletter = new Newsletter();
        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(campaignRepository.countByNewsletter(newsletter)).thenReturn(2L);

        Map<String, Object> result = controller.deleteNewsletter(1L);

        assertTrue(result.containsKey("error"));
        verify(newsletterRepository, never()).deleteById(any());
    }

    @Test
    void deleteNewsletter_whenNotUsed_deletes() {
        Newsletter newsletter = new Newsletter();
        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(campaignRepository.countByNewsletter(newsletter)).thenReturn(0L);
        when(statusRepository.findByNewsletter(newsletter)).thenReturn(List.of());

        Map<String, Object> result = controller.deleteNewsletter(1L);

        assertEquals(true, result.get("success"));
        verify(subscriptionRepository, times(1)).deleteByNewsletter(newsletter);
        verify(statusRepository, times(1)).deleteAll(List.of());
        verify(newsletterRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteNewsletter_whenNotFound_returnsError() {
        when(newsletterRepository.findById(1L)).thenReturn(Optional.empty());

        Map<String, Object> result = controller.deleteNewsletter(1L);

        assertTrue(result.containsKey("error"));
    }

    @Test
    void getNewsletterUsers_returnsPagedUsers() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        user.setId(5L);
        user.setEmail("a@b.com");
        UserNewsletterStatus status = new UserNewsletterStatus();
        status.setUser(user);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(statusRepository.findByNewsletter(eq(newsletter), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(status), PageRequest.of(0, 20), 1));

        Map<String, Object> result = controller.getNewsletterUsers(1L, 1, 20);

        assertEquals(1L, result.get("total"));
    }

    @Test
    void getNewsletterUsers_whenNotFound_returnsEmpty() {
        when(newsletterRepository.findById(1L)).thenReturn(Optional.empty());

        Map<String, Object> result = controller.getNewsletterUsers(1L, 1, 20);

        assertEquals(0, result.get("total"));
        assertTrue(((List<?>) result.get("users")).isEmpty());
    }

    @Test
    void getNewsletterSubscribers_returnsPagedSubscribers() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        user.setId(5L);
        user.setEmail("a@b.com");
        UserNewsletterSubscription subscription = new UserNewsletterSubscription();
        subscription.setUser(user);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(subscriptionRepository.findByNewsletter(eq(newsletter), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(subscription), PageRequest.of(0, 20), 1));

        Map<String, Object> result = controller.getNewsletterSubscribers(1L, 1, 20);

        assertEquals(1L, result.get("total"));
    }

    @Test
    void getAvailableUsersForNewsletter_returnsUnsubscribedUsers() {
        Newsletter newsletter = new Newsletter();
        User subscribed = new User();
        subscribed.setId(1L);
        User available = new User();
        available.setId(2L);
        available.setEmail("b@b.com");

        UserNewsletterSubscription sub = new UserNewsletterSubscription();
        sub.setUser(subscribed);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(subscriptionRepository.findByNewsletter(newsletter)).thenReturn(List.of(sub));
        when(userRepository.findAll()).thenReturn(List.of(subscribed, available));

        List<Map<String, Object>> result = controller.getAvailableUsersForNewsletter(1L);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).get("id"));
    }

    @Test
    void addUserToNewsletter_whenNotSubscribed_addsSubscription() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        user.setId(5L);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(subscriptionRepository.existsByNewsletterAndUser(newsletter, user)).thenReturn(false);

        ResponseEntity<?> response = controller.addUserToNewsletter(1L, Map.of("userId", 5L));

        assertEquals(200, response.getStatusCode().value());
        verify(subscriptionRepository, times(1)).save(any(UserNewsletterSubscription.class));
    }

    @Test
    void addUserToNewsletter_whenAlreadySubscribed_doesNotDuplicate() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        user.setId(5L);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(subscriptionRepository.existsByNewsletterAndUser(newsletter, user)).thenReturn(true);

        controller.addUserToNewsletter(1L, Map.of("userId", 5L));

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void addUserToNewsletter_whenNotFound_returnsBadRequest() {
        when(newsletterRepository.findById(1L)).thenReturn(Optional.empty());
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.addUserToNewsletter(1L, Map.of("userId", 5L));

        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void removeUserFromNewsletter_deletesSubscription() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        user.setId(5L);

        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        ResponseEntity<?> response = controller.removeUserFromNewsletter(1L, Map.of("userId", 5L));

        assertEquals(200, response.getStatusCode().value());
        verify(subscriptionRepository, times(1)).deleteByNewsletterAndUser(newsletter, user);
    }

    @Test
    void removeUserFromNewsletter_whenNotFound_returnsBadRequest() {
        when(newsletterRepository.findById(1L)).thenReturn(Optional.empty());
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.removeUserFromNewsletter(1L, Map.of("userId", 5L));

        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void viewNewsletter_whenExists_returnsView() {
        Newsletter newsletter = new Newsletter();
        when(newsletterRepository.findById(1L)).thenReturn(Optional.of(newsletter));

        String view = controller.viewNewsletter(1L, model);

        assertEquals("newsletter-view", view);
        verify(model).addAttribute("newsletter", newsletter);
    }

    @Test
    void viewNewsletter_whenNotFound_redirects() {
        when(newsletterRepository.findById(1L)).thenReturn(Optional.empty());

        String view = controller.viewNewsletter(1L, model);

        assertEquals("redirect:/api/campaigns", view);
    }
}