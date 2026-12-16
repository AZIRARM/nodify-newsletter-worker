package com.nodify.newsletter.controllers;

import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.repository.NewsletterRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserRepository;
import com.nodify.newsletter.controller.DashboardController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.Model;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private NewsletterRepository newsletterRepository;
    @Mock
    private UserNewsletterStatusRepository statusRepository;
    @Mock
    private Model model;

    @InjectMocks
    private DashboardController controller;

    @Test
    void dashboard_addsAttributesAndReturnsView() {
        when(userRepository.count()).thenReturn(10L);
        when(campaignRepository.count()).thenReturn(5L);
        when(statusRepository.count()).thenReturn(20L);
        when(statusRepository.countByOpenedTrue()).thenReturn(8L);
        when(campaignRepository.findAll()).thenReturn(List.of());

        String view = controller.dashboard(model);

        assertEquals("dashboard", view);
        verify(model).addAttribute("userCount", 10L);
        verify(model).addAttribute("campaignCount", 5L);
        verify(model).addAttribute("sentCount", 20L);
        verify(model).addAttribute("openedCount", 8L);
    }

    @Test
    void getStats_returnsCounts() {
        when(userRepository.count()).thenReturn(10L);
        when(campaignRepository.count()).thenReturn(5L);
        when(statusRepository.count()).thenReturn(20L);
        when(statusRepository.countByOpenedTrue()).thenReturn(8L);

        Map<String, Long> stats = controller.getStats();

        assertEquals(10L, stats.get("userCount"));
        assertEquals(5L, stats.get("campaignCount"));
        assertEquals(20L, stats.get("sentCount"));
        assertEquals(8L, stats.get("openedCount"));
    }
}