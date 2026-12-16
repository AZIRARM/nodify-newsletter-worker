package com.nodify.newsletter.repositories;

import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterSubscription;
import com.nodify.newsletter.repository.UserNewsletterSubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserNewsletterSubscriptionRepositoryTest {

    @Mock
    private UserNewsletterSubscriptionRepository repository;

    @Test
    void findByNewsletter_withPageable_returnsPage() {
        Newsletter newsletter = new Newsletter();
        Pageable pageable = PageRequest.of(0, 10);
        Page<UserNewsletterSubscription> page = new PageImpl<>(List.of(new UserNewsletterSubscription()));
        when(repository.findByNewsletter(newsletter, pageable)).thenReturn(page);

        Page<UserNewsletterSubscription> result = repository.findByNewsletter(newsletter, pageable);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void findByNewsletter_withoutPageable_returnsList() {
        Newsletter newsletter = new Newsletter();
        when(repository.findByNewsletter(newsletter)).thenReturn(List.of(new UserNewsletterSubscription()));

        List<UserNewsletterSubscription> result = repository.findByNewsletter(newsletter);

        assertEquals(1, result.size());
    }

    @Test
    void existsByNewsletterAndUser_whenExists_returnsTrue() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        when(repository.existsByNewsletterAndUser(newsletter, user)).thenReturn(true);

        assertTrue(repository.existsByNewsletterAndUser(newsletter, user));
    }

    @Test
    void existsByNewsletterAndUser_whenNotExists_returnsFalse() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        when(repository.existsByNewsletterAndUser(newsletter, user)).thenReturn(false);

        assertFalse(repository.existsByNewsletterAndUser(newsletter, user));
    }

    @Test
    void findByNewsletterAndUser_whenExists_returnsSubscription() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        UserNewsletterSubscription subscription = new UserNewsletterSubscription();
        when(repository.findByNewsletterAndUser(newsletter, user)).thenReturn(Optional.of(subscription));

        Optional<UserNewsletterSubscription> result = repository.findByNewsletterAndUser(newsletter, user);

        assertTrue(result.isPresent());
    }

    @Test
    void findByNewsletterAndUser_whenNotExists_returnsEmpty() {
        Newsletter newsletter = new Newsletter();
        User user = new User();
        when(repository.findByNewsletterAndUser(newsletter, user)).thenReturn(Optional.empty());

        Optional<UserNewsletterSubscription> result = repository.findByNewsletterAndUser(newsletter, user);

        assertTrue(result.isEmpty());
    }

    @Test
    void deleteByNewsletterAndUser_delegatesToRepository() {
        Newsletter newsletter = new Newsletter();
        User user = new User();

        repository.deleteByNewsletterAndUser(newsletter, user);

        verify(repository, times(1)).deleteByNewsletterAndUser(newsletter, user);
    }

    @Test
    void deleteByNewsletter_delegatesToRepository() {
        Newsletter newsletter = new Newsletter();

        repository.deleteByNewsletter(newsletter);

        verify(repository, times(1)).deleteByNewsletter(newsletter);
    }

    @Test
    void deleteByUser_delegatesToRepository() {
        User user = new User();

        repository.deleteByUser(user);

        verify(repository, times(1)).deleteByUser(user);
    }
}