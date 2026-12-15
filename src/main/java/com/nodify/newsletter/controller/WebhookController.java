package com.nodify.newsletter.controller;

import com.nodify.newsletter.dto.NodifyContent;
import com.nodify.newsletter.dto.WebhookPayload;
import com.nodify.newsletter.dto.WebhookTriggerPayload;
import com.nodify.newsletter.model.Campaign;
import com.nodify.newsletter.model.Newsletter;
import com.nodify.newsletter.model.User;
import com.nodify.newsletter.model.UserNewsletterStatus;
import com.nodify.newsletter.model.UserNewsletterSubscription;
import com.nodify.newsletter.repository.CampaignRepository;
import com.nodify.newsletter.repository.NewsletterRepository;
import com.nodify.newsletter.repository.UserNewsletterStatusRepository;
import com.nodify.newsletter.repository.UserNewsletterSubscriptionRepository;
import com.nodify.newsletter.repository.UserRepository;
import com.nodify.newsletter.service.CampaignService;
import com.nodify.newsletter.service.NewsletterService;
import com.nodify.newsletter.service.NodifyClient;
import com.nodify.newsletter.service.SchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    @Value("${webhook.secret:}")
    private String webhookSecret;

    @Autowired
    private NodifyClient nodifyClient;

    @Autowired
    private NewsletterService newsletterService;

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private CampaignRepository campaignRepository;

    @Autowired
    private SchedulerService schedulerService;

    @Autowired
    private UserNewsletterStatusRepository statusRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserNewsletterSubscriptionRepository subscriptionRepository;

    @Autowired
    private NewsletterRepository newsletterRepository;

    @PostMapping("/trigger")
    public ResponseEntity<?> triggerNewsletter(
            @RequestBody WebhookTriggerPayload triggerPayload,
            @RequestHeader(value = "X-Api-Key", required = false) String apiKey
    ) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Webhook secret is not configured"));
        }

        if (apiKey == null || apiKey.isBlank()
                || !MessageDigest.isEqual(
                        webhookSecret.trim().getBytes(StandardCharsets.UTF_8),
                        apiKey.trim().getBytes(StandardCharsets.UTF_8)
                )) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized"));
        }

        if (triggerPayload == null
                || triggerPayload.getContentConfigurationCode() == null
                || triggerPayload.getContentConfigurationCode().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "contentConfigurationCode is required"));
        }

        WebhookPayload payload;

        try {
            payload = nodifyClient.fetchWebhookConfiguration(
                    triggerPayload.getContentConfigurationCode()
            );
        } catch (Exception e) {
            return ResponseEntity.status(502)
                    .body(Map.of(
                            "error", "Unable to retrieve Nodify configuration",
                            "message", e.getMessage()
                    ));
        }

        if (payload == null || payload.getClientPayload() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid Nodify configuration"));
        }

        WebhookPayload.ClientPayload clientPayload = payload.getClientPayload();

        String campaignCode = clientPayload.getCampaignCode();
        String newsletterCode = clientPayload.getNewsletterCode();
        String contentCode = clientPayload.getContentCode();
        String scheduledStartStr = clientPayload.getScheduledStart();
        String startDateStr = clientPayload.getStartDate();
        String endDateStr = clientPayload.getEndDate();
        String title = clientPayload.getTitle();
        String subject = clientPayload.getSubject();

        List<String> emails = clientPayload.getEmails();

        if (newsletterCode == null || newsletterCode.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "newsletterCode is required"));
        }

        if (contentCode == null || contentCode.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "contentCode is required"));
        }

        LocalDateTime startDate = null;
        LocalDateTime endDate = null;
        LocalDateTime scheduledStart = null;

        try {
            if (startDateStr != null && !startDateStr.isBlank()) {
                startDate = LocalDateTime.parse(startDateStr);
            }

            if (endDateStr != null && !endDateStr.isBlank()) {
                endDate = LocalDateTime.parse(endDateStr);
            }

            if (scheduledStartStr != null && !scheduledStartStr.isBlank()) {
                scheduledStart = LocalDateTime.parse(scheduledStartStr);
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid date format"));
        }

        Newsletter newsletter = newsletterService.findOrCreateByCode(newsletterCode);

        NodifyContent content;

        try {
            content = nodifyClient.fetchContent(contentCode, title, subject);
        } catch (Exception e) {
            return ResponseEntity.status(502)
                    .body(Map.of(
                            "error", "Unable to retrieve newsletter content",
                            "message", e.getMessage()
                    ));
        }

        newsletter = newsletterService.updateFromNodifyContent(newsletter, content);

        if (emails != null && !emails.isEmpty()) {
            for (String email : emails) {
                if (email == null || email.isBlank()) {
                    continue;
                }

                User user = userRepository.findByEmail(email).orElse(null);

                if (user == null) {
                    user = new User();
                    user.setEmail(email);
                    user.setCreatedAt(LocalDateTime.now());
                    user = userRepository.save(user);
                }

                if (!subscriptionRepository.existsByNewsletterAndUser(newsletter, user)) {
                    UserNewsletterSubscription subscription =
                            new UserNewsletterSubscription();

                    subscription.setNewsletter(newsletter);
                    subscription.setUser(user);
                    subscription.setSubscribedAt(LocalDateTime.now());

                    subscriptionRepository.save(subscription);
                }
            }
        }

        if (campaignCode != null && !campaignCode.isBlank()) {
            Campaign campaign = campaignService.findOrCreateByCode(campaignCode);

            campaign.setNewsletter(newsletter);
            campaign.setName(campaignCode);
            campaign.setCampaignCode(campaignCode);

            if (startDate != null) {
                campaign.setStartDate(startDate);
            }

            if (endDate != null) {
                campaign.setEndDate(endDate);
            }

            if (scheduledStart != null) {
                campaign.setScheduledStart(scheduledStart);
                campaign.setStatus("SCHEDULED");
                campaignRepository.save(campaign);
            } else {
                campaign.setStatus("SENDING");
                campaignRepository.save(campaign);
                schedulerService.startCampaign(campaign);
            }

            return ResponseEntity.ok().body(Map.of(
                    "success", true,
                    "campaignId", campaign.getId(),
                    "campaignCode", campaign.getCampaignCode(),
                    "newsletterId", newsletter.getId(),
                    "newsletterCode", newsletter.getNewsletterCode(),
                    "contentConfigurationCode",
                    triggerPayload.getContentConfigurationCode()
            ));
        }

        return ResponseEntity.ok().body(Map.of(
                "success", true,
                "newsletterId", newsletter.getId(),
                "newsletterCode", newsletter.getNewsletterCode(),
                "contentConfigurationCode",
                triggerPayload.getContentConfigurationCode()
        ));
    }

    @GetMapping("/track/{trackingId}")
    public void trackOpen(@PathVariable String trackingId) {
        UserNewsletterStatus status = statusRepository
                .findByTrackingId(trackingId)
                .orElse(null);

        if (status != null && !status.getOpened()) {
            status.setOpened(true);
            status.setOpenedAt(LocalDateTime.now());
            status.setImpacted(true);
            statusRepository.save(status);
        }
    }

    @GetMapping("/unsubscribe")
    @ResponseBody
    public ResponseEntity<?> unsubscribe(
            @RequestParam String email,
            @RequestParam String newsletter
    ) {
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email is required"));
        }

        if (newsletter == null || newsletter.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Newsletter ID or code is required"));
        }

        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "User not found"));
        }

        User user = userOpt.get();
        Newsletter newsletterObj;

        try {
            Long id = Long.parseLong(newsletter);
            newsletterObj = newsletterRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            newsletterObj = newsletterRepository
                    .findByNewsletterCode(newsletter)
                    .orElse(null);
        }

        if (newsletterObj == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Newsletter not found"));
        }

        subscriptionRepository.deleteByNewsletterAndUser(newsletterObj, user);

        return ResponseEntity.ok().body(Map.of(
                "success", true,
                "message", "Unsubscribed successfully"
        ));
    }

    @GetMapping("/subscribe")
    @ResponseBody
    public ResponseEntity<?> subscribe(
            @RequestParam String email,
            @RequestParam String newsletter
    ) {
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email is required"));
        }

        if (newsletter == null || newsletter.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Newsletter ID or code is required"));
        }

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            user = new User();
            user.setEmail(email);
            user.setCreatedAt(LocalDateTime.now());
            user = userRepository.save(user);
        }

        Newsletter newsletterObj;

        try {
            Long id = Long.parseLong(newsletter);
            newsletterObj = newsletterRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            newsletterObj = newsletterRepository
                    .findByNewsletterCode(newsletter)
                    .orElse(null);
        }

        if (newsletterObj == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Newsletter not found"));
        }

        if (!subscriptionRepository.existsByNewsletterAndUser(newsletterObj, user)) {
            UserNewsletterSubscription subscription =
                    new UserNewsletterSubscription();

            subscription.setNewsletter(newsletterObj);
            subscription.setUser(user);
            subscription.setSubscribedAt(LocalDateTime.now());

            subscriptionRepository.save(subscription);
        }

        return ResponseEntity.ok().body(Map.of(
                "success", true,
                "message", "Subscribed successfully"
        ));
    }
}